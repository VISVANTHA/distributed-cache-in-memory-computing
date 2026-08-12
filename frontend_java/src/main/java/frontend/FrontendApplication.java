package frontend;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import shared.CacheConfiguration;

/**
 * Frontend dashboard server that communicates with the backend cache API.
 */
public class FrontendApplication {
    public static void main(String[] args) throws Exception {
        String configPath = args.length > 0 ? args[0] : "config/cache.properties";
        if (!new File(configPath).exists()) {
            throw new IllegalStateException("Missing config: " + configPath);
        }
        CacheConfiguration config = CacheConfiguration.load(configPath);
        String backendUrl = "http://127.0.0.1:" + config.getBackendPort();
        CacheClient client = new CacheClient(backendUrl);
        CacheDashboard dashboard = new CacheDashboard(
                client,
                config.getFrontendJava(),
                config.getBackendJava(),
                config.getBranch());

        HttpServer server = HttpServer.create(new InetSocketAddress(config.getFrontendPort()), 0);
        server.createContext("/", new DashboardHandler(dashboard));
        server.createContext("/action/put", new PutHandler(client));
        server.createContext("/action/get", new GetHandler(client));
        server.createContext("/action/delete", new DeleteHandler(client));
        server.createContext("/health", new LocalHealthHandler());
        server.setExecutor(null);
        server.start();
        System.out.println("Frontend listening on http://127.0.0.1:" + config.getFrontendPort());
        System.out.println("Backend API expected at " + backendUrl);
    }

    private static void redirect(HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().add("Location", location);
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }

    private static void write(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        OutputStream os = exchange.getResponseBody();
        os.write(bytes);
        os.close();
    }

    private static Map<String, String> form(HttpExchange exchange) throws IOException {
        InputStreamReaderSafe reader = new InputStreamReaderSafe(exchange.getRequestBody());
        String body = reader.readFully();
        Map<String, String> map = new HashMap<String, String>();
        if (body == null || body.isEmpty()) {
            return map;
        }
        String[] parts = body.split("&");
        for (String part : parts) {
            int idx = part.indexOf('=');
            if (idx > 0) {
                String k = java.net.URLDecoder.decode(part.substring(0, idx), "UTF-8");
                String v = java.net.URLDecoder.decode(part.substring(idx + 1), "UTF-8");
                map.put(k, v);
            }
        }
        return map;
    }

    private static class InputStreamReaderSafe {
        private final java.io.InputStream in;

        InputStreamReaderSafe(java.io.InputStream in) {
            this.in = in;
        }

        String readFully() throws IOException {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[1024];
            int n;
            while ((n = in.read(buf)) >= 0) {
                out.write(buf, 0, n);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static class DashboardHandler implements HttpHandler {
        private final CacheDashboard dashboard;

        DashboardHandler(CacheDashboard dashboard) {
            this.dashboard = dashboard;
        }

        public void handle(HttpExchange exchange) throws IOException {
            try {
                write(exchange, 200, "text/html; charset=utf-8", dashboard.renderHtml());
            } catch (Exception ex) {
                write(exchange, 503, "text/html; charset=utf-8",
                        "<html><body><h1>Dashboard unavailable</h1><p>"
                                + ex.getMessage()
                                + "</p><p>Ensure backend is running.</p></body></html>");
            }
        }
    }

    private static class PutHandler implements HttpHandler {
        private final CacheClient client;

        PutHandler(CacheClient client) {
            this.client = client;
        }

        public void handle(HttpExchange exchange) throws IOException {
            try {
                Map<String, String> form = form(exchange);
                client.put(form.get("key"), form.get("value"));
            } catch (Exception ex) {
                write(exchange, 500, "text/plain; charset=utf-8", ex.getMessage());
                return;
            }
            redirect(exchange, "/");
        }
    }

    private static class GetHandler implements HttpHandler {
        private final CacheClient client;

        GetHandler(CacheClient client) {
            this.client = client;
        }

        public void handle(HttpExchange exchange) throws IOException {
            try {
                Map<String, String> form = form(exchange);
                client.get(form.get("key"));
            } catch (Exception ex) {
                write(exchange, 500, "text/plain; charset=utf-8", ex.getMessage());
                return;
            }
            redirect(exchange, "/");
        }
    }

    private static class DeleteHandler implements HttpHandler {
        private final CacheClient client;

        DeleteHandler(CacheClient client) {
            this.client = client;
        }

        public void handle(HttpExchange exchange) throws IOException {
            try {
                Map<String, String> form = form(exchange);
                client.delete(form.get("key"));
            } catch (Exception ex) {
                write(exchange, 500, "text/plain; charset=utf-8", ex.getMessage());
                return;
            }
            redirect(exchange, "/");
        }
    }

    private static class LocalHealthHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            write(exchange, 200, "application/json; charset=utf-8",
                    "{\"status\":\"healthy\",\"component\":\"frontend\"}");
        }
    }
}
