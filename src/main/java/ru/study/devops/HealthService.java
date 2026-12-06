package ru.study.devops;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class HealthService {
    record Response(int status, String body) {}

    static Response route(String method, String path) {
        if (!"/health".equals(path)) {
            return new Response(404, "Not found");
        }
        if (!"GET".equals(method)) {
            return new Response(405, "Method not allowed");
        }
        return new Response(200, "OK");
    }

    private static void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            Response response = route(exchange.getRequestMethod(), exchange.getRequestURI().getPath());
            if (response.status() == 405) {
                exchange.getResponseHeaders().set("Allow", "GET");
            }
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            if ("HEAD".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(response.status(), -1);
                return;
            }
            byte[] body = response.body().getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(response.status(), body.length);
            exchange.getResponseBody().write(body);
        }
    }

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", HealthService::handle);
        server.start();
    }
}
