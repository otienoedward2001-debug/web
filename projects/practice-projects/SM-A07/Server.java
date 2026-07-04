import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

public class Server {
    private static final int PORT = 8080;
    private static final Path ROOT = Paths.get(".").toAbsolutePath().normalize();
    private static final Path PROJECTS_ROOT = ROOT.resolve("projects").normalize();

    public static void main(String[] args) throws IOException {
        Files.createDirectories(PROJECTS_ROOT);
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.createContext("/", new StaticFileHandler());
        server.createContext("/api/projects/upload", new UploadHandler());
        server.setExecutor(null);
        server.start();
        System.out.println("Portfolio server running at http://localhost:" + PORT + "/");
    }

    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String requestPath = exchange.getRequestURI().getPath();
            if (requestPath.equals("/")) {
                requestPath = "/index.html";
            }

            Path filePath = ROOT.resolve("." + requestPath).normalize();
            if (!filePath.startsWith(ROOT)) {
                sendResponse(exchange, 404, "Not Found");
                return;
            }

            if (Files.isDirectory(filePath)) {
                Path indexFile = filePath.resolve("index.html");
                if (Files.exists(indexFile)) {
                    filePath = indexFile;
                } else {
                    sendResponse(exchange, 404, "Not Found");
                    return;
                }
            }

            if (!Files.exists(filePath)) {
                sendResponse(exchange, 404, "Not Found");
                return;
            }

            String contentType = contentTypeFor(filePath);
            byte[] bytes = Files.readAllBytes(filePath);
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream outputStream = exchange.getResponseBody()) {
                outputStream.write(bytes);
            }
        }

        private void sendResponse(HttpExchange exchange, int statusCode, String message) throws IOException {
            byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(statusCode, bytes.length);
            try (OutputStream outputStream = exchange.getResponseBody()) {
                outputStream.write(bytes);
            }
        }

        private String contentTypeFor(Path filePath) {
            String fileName = filePath.getFileName().toString().toLowerCase();
            if (fileName.endsWith(".html")) {
                return "text/html; charset=utf-8";
            }
            if (fileName.endsWith(".css")) {
                return "text/css; charset=utf-8";
            }
            if (fileName.endsWith(".js")) {
                return "application/javascript; charset=utf-8";
            }
            if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg") || fileName.endsWith(".png") || fileName.endsWith(".svg") || fileName.endsWith(".gif")) {
                return "image/" + (fileName.endsWith(".svg") ? "svg+xml" : fileName.substring(fileName.lastIndexOf('.') + 1));
            }
            return "application/octet-stream";
        }
    }

    static class UploadHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "Method Not Allowed");
                return;
            }

            byte[] bodyBytes = exchange.getRequestBody().readAllBytes();
            String rawBody = new String(bodyBytes, StandardCharsets.UTF_8);
            String folderName = extractString(rawBody, "folderName");
            List<String> fileEntries = extractFileEntries(rawBody);

            if (folderName == null || folderName.isBlank() || fileEntries.isEmpty()) {
                sendResponse(exchange, 400, "Invalid upload payload");
                return;
            }

            Path destinationFolder = PROJECTS_ROOT.resolve(folderName).normalize();
            if (!destinationFolder.startsWith(PROJECTS_ROOT)) {
                sendResponse(exchange, 400, "Invalid destination");
                return;
            }

            Files.createDirectories(destinationFolder);
            int writtenFiles = 0;

            for (String entry : fileEntries) {
                String[] parts = entry.split("::", 2);
                if (parts.length != 2) {
                    continue;
                }
                String relativePath = parts[0];
                String content = parts[1];
                if (relativePath.isBlank()) {
                    continue;
                }

                Path targetPath = destinationFolder.resolve(relativePath).normalize();
                if (!targetPath.startsWith(destinationFolder)) {
                    continue;
                }

                Path parent = targetPath.getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }

                byte[] bytes = Base64.getDecoder().decode(content);
                Files.write(targetPath, bytes, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
                writtenFiles++;
            }

            String json = "{\"folderName\":\"" + folderName + "\",\"count\":" + writtenFiles + "}";
            byte[] responseBytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, responseBytes.length);
            try (OutputStream outputStream = exchange.getResponseBody()) {
                outputStream.write(responseBytes);
            }
        }

        private void sendResponse(HttpExchange exchange, int statusCode, String message) throws IOException {
            byte[] bytes = message.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(statusCode, bytes.length);
            try (OutputStream outputStream = exchange.getResponseBody()) {
                outputStream.write(bytes);
            }
        }

        private String extractString(String body, String field) {
            String marker = "\"" + field + "\"";
            int start = body.indexOf(marker);
            if (start < 0) {
                return null;
            }
            int colon = body.indexOf(':', start);
            int firstQuote = body.indexOf('"', colon + 1);
            int secondQuote = body.indexOf('"', firstQuote + 1);
            if (firstQuote < 0 || secondQuote < 0) {
                return null;
            }
            return body.substring(firstQuote + 1, secondQuote);
        }

        private List<String> extractFileEntries(String body) {
            List<String> entries = new ArrayList<>();
            String marker = "\"files\"";
            int start = body.indexOf(marker);
            if (start < 0) {
                return entries;
            }
            int arrayStart = body.indexOf('[', start);
            int arrayEnd = body.lastIndexOf(']');
            if (arrayStart < 0 || arrayEnd < 0 || arrayEnd <= arrayStart) {
                return entries;
            }
            String arrayBody = body.substring(arrayStart + 1, arrayEnd);
            String[] objects = arrayBody.split("\\},");
            for (String object : objects) {
                String cleanObject = object.trim();
                if (!cleanObject.startsWith("{")) {
                    continue;
                }
                if (!cleanObject.endsWith("}")) {
                    cleanObject += "}";
                }
                String path = extractString(cleanObject, "path");
                String content = extractString(cleanObject, "content");
                if (path != null && content != null) {
                    entries.add(path + "::" + content);
                }
            }
            return entries;
        }
    }
}
