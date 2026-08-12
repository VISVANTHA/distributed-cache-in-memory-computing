package frontend;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import org.json.JSONObject;

/**
 * HTTP client for the backend cache API.
 */
public class CacheClient {
    private final String baseUrl;

    public CacheClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public JSONObject getHealth() throws Exception {
        return getJson("/health");
    }

    public JSONObject getVersion() throws Exception {
        return getJson("/version");
    }

    public JSONObject getStats() throws Exception {
        return getJson("/cache/stats");
    }

    public JSONObject getNodes() throws Exception {
        return getJson("/cache/nodes");
    }

    public JSONObject get(String key) throws Exception {
        return getJson("/cache/" + key);
    }

    public JSONObject getReplica(String key) throws Exception {
        return getJson("/cache/" + key + "?replica=true");
    }

    public JSONObject put(String key, String value) throws Exception {
        return put(key, value, 0L);
    }

    public JSONObject put(String key, String value, long ttlMs) throws Exception {
        JSONObject body = new JSONObject();
        body.put("value", value);
        if (ttlMs > 0L) {
            body.put("ttl_ms", ttlMs);
        }
        return sendJson("PUT", "/cache/" + key, body.toString());
    }

    public JSONObject delete(String key) throws Exception {
        return sendJson("DELETE", "/cache/" + key, null);
    }

    private JSONObject getJson(String path) throws Exception {
        return sendJson("GET", path, null);
    }

    private JSONObject sendJson(String method, String path, String body) throws Exception {
        URL url = new URL(baseUrl + path);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setConnectTimeout(5000);
        conn.setReadTimeout(5000);
        if (body != null) {
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            OutputStream os = conn.getOutputStream();
            try {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            } finally {
                os.close();
            }
        }
        int code = conn.getResponseCode();
        InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
        if (in == null) {
            return new JSONObject().put("status", "ERROR").put("http_code", code);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[1024];
        int n;
        while ((n = in.read(buf)) >= 0) {
            out.write(buf, 0, n);
        }
        in.close();
        String text = new String(out.toByteArray(), StandardCharsets.UTF_8);
        if (text == null || text.trim().isEmpty()) {
            return new JSONObject().put("status", "EMPTY").put("http_code", code);
        }
        return new JSONObject(text);
    }
}
