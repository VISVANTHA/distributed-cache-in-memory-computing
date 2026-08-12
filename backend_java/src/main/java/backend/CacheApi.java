package backend;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import org.json.JSONObject;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import cache.CacheStatistics;
import shared.CacheRequest;
import shared.CacheResponse;
import shared.VersionInfo;

/**
 * Minimal HTTP cache API.
 */
public class CacheApi {
    private final CacheService service;
    private HttpServer server;

    public CacheApi(CacheService service) {
        this.service = service;
    }

    public void start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/health", new HealthHandler());
        server.createContext("/version", new VersionHandler());
        server.createContext("/cache/stats", new StatsHandler());
        server.createContext("/cache/nodes", new NodesHandler());
        server.createContext("/cache/", new CacheKeyHandler());
        server.setExecutor(null);
        server.start();
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void writeJson(HttpExchange exchange, int status, JSONObject body) throws IOException {
        byte[] bytes = body.toString().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(status, bytes.length);
        OutputStream os = exchange.getResponseBody();
        os.write(bytes);
        os.close();
    }

    private String readBody(HttpExchange exchange) throws IOException {
        InputStream in = exchange.getRequestBody();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[1024];
        int n;
        while ((n = in.read(buf)) >= 0) {
            out.write(buf, 0, n);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private Map<String, String> query(URI uri) {
        Map<String, String> map = new HashMap<String, String>();
        String q = uri.getRawQuery();
        if (q == null || q.isEmpty()) {
            return map;
        }
        String[] parts = q.split("&");
        for (String part : parts) {
            int idx = part.indexOf('=');
            if (idx > 0) {
                map.put(part.substring(0, idx), part.substring(idx + 1));
            }
        }
        return map;
    }

    private class HealthHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            CacheManager manager = service.getManager();
            JSONObject json = new JSONObject();
            boolean healthy = manager != null && manager.isReady();
            json.put("status", healthy ? "healthy" : "unhealthy");
            json.put("cache", healthy ? "available" : "unavailable");
            json.put("nodes", manager == null ? 0 : manager.getRegistry().size());
            writeJson(exchange, 200, json);
        }
    }

    private class VersionHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            CacheManager manager = service.getManager();
            VersionInfo info = new VersionInfo(
                    manager.getConfig().getFrontendJava(),
                    manager.getConfig().getBackendJava(),
                    manager.getConfig().getBranch(),
                    manager.isReady() ? "ready" : "stopped");
            writeJson(exchange, 200, info.toJson());
        }
    }

    private class StatsHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            CacheStatistics stats = service.getManager().getStatistics();
            writeJson(exchange, 200, stats.toJson());
        }
    }

    private class NodesHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            CacheManager manager = service.getManager();
            JSONObject json = new JSONObject();
            json.put("node_count", manager.getRegistry().size());
            StringBuilder ids = new StringBuilder();
            for (int i = 0; i < manager.getRegistry().size(); i++) {
                if (i > 0) {
                    ids.append(",");
                }
                ids.append(manager.getRegistry().get(i).getId());
            }
            json.put("nodes", ids.toString());
            writeJson(exchange, 200, json);
        }
    }

    private class CacheKeyHandler implements HttpHandler {
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            String prefix = "/cache/";
            if (!path.startsWith(prefix) || path.length() <= prefix.length()) {
                writeJson(exchange, 400, CacheResponse.error("key required").toJson());
                return;
            }
            String key = path.substring(prefix.length());
            String method = exchange.getRequestMethod();
            Map<String, String> q = query(exchange.getRequestURI());

            if ("GET".equalsIgnoreCase(method)) {
                boolean forceReplica = "true".equalsIgnoreCase(q.get("replica"));
                CacheResponse response = service.getManager().get(key, forceReplica);
                JSONObject json = response.toJson();
                json.put("primary_node", service.getManager().primaryNodeId(key));
                json.put("replica_node", service.getManager().replicaNodeId(key));
                writeJson(exchange, "NOT_FOUND".equals(response.getStatus()) ? 404 : 200, json);
                return;
            }
            if ("PUT".equalsIgnoreCase(method)) {
                String body = readBody(exchange);
                String value = body;
                long ttl = 0L;
                if (body != null && body.trim().startsWith("{")) {
                    JSONObject obj = new JSONObject(body);
                    value = obj.optString("value", body);
                    ttl = obj.optLong("ttl_ms", 0L);
                }
                if (q.containsKey("ttlMs")) {
                    ttl = Long.parseLong(q.get("ttlMs"));
                }
                CacheResponse response = service.execute(new CacheRequest("PUT", key, value, ttl));
                writeJson(exchange, 200, response.toJson());
                return;
            }
            if ("DELETE".equalsIgnoreCase(method)) {
                CacheResponse response = service.execute(new CacheRequest("DELETE", key, null, 0L));
                writeJson(exchange, 200, response.toJson());
                return;
            }
            writeJson(exchange, 405, CacheResponse.error("method not allowed").toJson());
        }
    }
}
