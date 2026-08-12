package shared;

import org.json.JSONObject;

/**
 * Cache operation response.
 */
public class CacheResponse {
    private final String status;
    private final String key;
    private final String value;
    private final String message;
    private final boolean hit;

    public CacheResponse(String status, String key, String value, String message, boolean hit) {
        this.status = status;
        this.key = key;
        this.value = value;
        this.message = message;
        this.hit = hit;
    }

    public static CacheResponse success(String key, String value, boolean hit) {
        return new CacheResponse("SUCCESS", key, value, "ok", hit);
    }

    public static CacheResponse notFound(String key) {
        return new CacheResponse("NOT_FOUND", key, null, "missing", false);
    }

    public static CacheResponse error(String message) {
        return new CacheResponse("ERROR", null, null, message, false);
    }

    public JSONObject toJson() {
        JSONObject json = new JSONObject();
        json.put("status", status);
        if (key != null) {
            json.put("key", key);
        }
        if (value != null) {
            json.put("value", value);
        }
        json.put("message", message);
        json.put("hit", hit);
        return json;
    }

    public String getStatus() {
        return status;
    }

    public String getKey() {
        return key;
    }

    public String getValue() {
        return value;
    }

    public String getMessage() {
        return message;
    }

    public boolean isHit() {
        return hit;
    }
}
