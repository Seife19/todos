package com.todoapp.controller;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.todoapp.model.Todo;
import com.todoapp.dto.PageResponse;
import com.todoapp.service.NotFoundException;
import com.todoapp.service.TodoService;
import com.todoapp.service.ValidationException;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public class TodoController implements HttpHandler {

    private static final Pattern ID_PATH = Pattern.compile("^/api/todos/(\\d+)$");
    private static final Pattern COMPLETE_PATH = Pattern.compile("^/api/todos/(\\d+)/complete$");

    private final TodoService todoService = new TodoService();
    private final Gson gson = new GsonBuilder().create();

    @Override
    public void handle(HttpExchange exchange) {
        String method = exchange.getRequestMethod();
        String path = exchange.getRequestURI().getPath();

        try {
            applyCorsHeaders(exchange);// CORS headers for all responses

            if ("OPTIONS".equalsIgnoreCase(method)) {// can i send post request to the server from the browser?
                sendRaw(exchange, 204, "");
                return;
            }

            Matcher idMatcher = ID_PATH.matcher(path);
            Matcher completeMatcher = COMPLETE_PATH.matcher(path);

            if (path.equals("/api/todos") && method.equals("GET")) {
                handleGetAll(exchange);
            } else if (path.equals("/api/todos") && method.equals("POST")) {
                handleCreate(exchange);
            } else if (path.equals("/api/todos") && method.equals("DELETE")) {
                handleDeleteAll(exchange);
            } else if (idMatcher.matches() && method.equals("GET")) {
                handleGetOne(exchange, Long.parseLong(idMatcher.group(1)));
            } else if (idMatcher.matches() && method.equals("PUT")) {
                handleUpdate(exchange, Long.parseLong(idMatcher.group(1)));
            } else if (idMatcher.matches() && method.equals("DELETE")) {
                handleDeleteOne(exchange, Long.parseLong(idMatcher.group(1)));
            } else if (completeMatcher.matches() && method.equals("PATCH")) {
                handleSetCompleted(exchange, Long.parseLong(completeMatcher.group(1)));
            } else {
                sendError(exchange, 404, "Route not found: " + method + " " + path);
            }
        } catch (ValidationException e) {
            sendError(exchange, 400, e.getMessage());
        } catch (NotFoundException e) {
            sendError(exchange, 404, e.getMessage());
        } catch (NumberFormatException e) {
            sendError(exchange, 400, "Invalid id format");
        } catch (Exception e) {
            e.printStackTrace();
            sendError(exchange, 500, "Unexpected server error: " + e.getMessage());
        } finally {
            exchange.close();
        }
    }

    // ------------------------------------------------------------------
    // Route handlers
    // ------------------------------------------------------------------

    private void handleGetAll(HttpExchange exchange) throws IOException {
        Map<String, String> query = parseQuery(exchange.getRequestURI().getRawQuery());
        String search = query.get("search");
        int page = parsePositiveInt(query.get("page"), 1);
        int size = parsePositiveInt(query.get("size"), 5);
        PageResponse<Todo> result = todoService.getPage(page, size, search);
        sendJson(exchange, 200, result);
    }

    private int parsePositiveInt(String value, int fallback) {
        if (value == null || value.isBlank()) return fallback;
        try {
            return Math.max(Integer.parseInt(value), 1);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private void handleGetOne(HttpExchange exchange, Long id) throws IOException {
        Todo todo = todoService.getById(id);
        sendJson(exchange, 200, todo);
    }

    private void handleCreate(HttpExchange exchange) throws IOException {
        Todo incoming = readBody(exchange, Todo.class);
        Todo created = todoService.create(incoming);
        sendJson(exchange, 201, created);
    }

    private void handleUpdate(HttpExchange exchange, Long id) throws IOException {
        Todo incoming = readBody(exchange, Todo.class);
        Todo updated = todoService.update(id, incoming);
        sendJson(exchange, 200, updated);
    }

    private void handleSetCompleted(HttpExchange exchange, Long id) throws IOException {
        Map<?, ?> body = readBody(exchange, Map.class);
        boolean completed = body != null && Boolean.TRUE.equals(body.get("completed"));
        Todo updated = todoService.setCompleted(id, completed);
        sendJson(exchange, 200, updated);
    }

    private void handleDeleteOne(HttpExchange exchange, Long id) throws IOException {
        todoService.deleteById(id);
        sendJson(exchange, 200, Map.of("message", "Todo " + id + " deleted"));
    }

    private void handleDeleteAll(HttpExchange exchange) throws IOException {
        int count = todoService.deleteAll();
        sendJson(exchange, 200, Map.of("message", "Deleted " + count + " todo(s)", "count", count));
    }

    // ------------------------------------------------------------------
    // HTTP plumbing helpers
    // ------------------------------------------------------------------

    private void applyCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS");
        exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type, Authorization");// allowing extra information like json
    }

    private <T> T readBody(HttpExchange exchange, Class<T> clazz) throws IOException {
        try (InputStream is = exchange.getRequestBody()) {
            String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            if (body.isBlank()) {
                return null;
            }
            return gson.fromJson(body, clazz);
        } catch (com.google.gson.JsonSyntaxException e) {
            throw new ValidationException("Malformed JSON in request body");
        }
    }

    private void sendJson(HttpExchange exchange, int statusCode, Object payload) throws IOException {
        String json = gson.toJson(payload);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");//Tells the client's browser
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private void sendError(HttpExchange exchange, int statusCode, String message) {
        try {
            sendJson(exchange, statusCode, Map.of("error", message));
        } catch (IOException ignored) {
            // response already broken; nothing more we can do
        }
    }

    private void sendRaw(HttpExchange exchange, int statusCode, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    private Map<String, String> parseQuery(String rawQuery) {
        Map<String, String> result = new HashMap<>();
        if (rawQuery == null || rawQuery.isBlank()) {
            return result;
        }
        for (String pair : rawQuery.split("&")) {
            String[] kv = pair.split("=", 2);
            String key = java.net.URLDecoder.decode(kv[0], StandardCharsets.UTF_8); //They get replaced by characters like %20
            String value = kv.length > 1 ? java.net.URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";
            result.put(key, value);
        }
        return result;
    }
}
