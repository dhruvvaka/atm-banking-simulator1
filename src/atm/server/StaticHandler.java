package atm.server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Serves static HTML, CSS, and JavaScript files from the frontend/ directory.
 */
public class StaticHandler implements HttpHandler {
    private final Path frontendRoot;

    public StaticHandler(String frontendDir) {
        this.frontendRoot = Paths.get(frontendDir).toAbsolutePath().normalize();
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
            sendText(exchange, 405, "Method Not Allowed");
            return;
        }

        String requestPath = exchange.getRequestURI().getPath();
        if (requestPath == null || "/".equals(requestPath) || requestPath.isEmpty()) {
            requestPath = "/index.html";
        }

        String relativePath = requestPath.startsWith("/") ? requestPath.substring(1) : requestPath;
        Path target = frontendRoot.resolve(relativePath).normalize();

        if (!target.startsWith(frontendRoot) || !Files.exists(target) || Files.isDirectory(target)) {
            sendText(exchange, 404, "404 Not Found");
            return;
        }

        byte[] content = Files.readAllBytes(target);
        exchange.getResponseHeaders().set("Content-Type", getContentType(target.getFileName().toString()));
        exchange.sendResponseHeaders(200, content.length);
        OutputStream out = exchange.getResponseBody();
        out.write(content);
        out.close();
    }

    private String getContentType(String fileName) {
        if (fileName.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (fileName.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (fileName.endsWith(".js")) {
            return "application/javascript; charset=utf-8";
        }
        if (fileName.endsWith(".svg")) {
            return "image/svg+xml";
        }
        return "text/plain; charset=utf-8";
    }

    private void sendText(HttpExchange exchange, int statusCode, String message) throws IOException {
        byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        OutputStream out = exchange.getResponseBody();
        out.write(bytes);
        out.close();
    }
}
