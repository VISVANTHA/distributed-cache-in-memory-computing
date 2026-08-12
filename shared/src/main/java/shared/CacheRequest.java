package shared;

/**
 * Cache operation request.
 */
public class CacheRequest {
    private final String operation;
    private final String key;
    private final String value;
    private final long ttlMs;

    public CacheRequest(String operation, String key, String value, long ttlMs) {
        this.operation = operation;
        this.key = key;
        this.value = value;
        this.ttlMs = ttlMs;
    }

    public String getOperation() {
        return operation;
    }

    public String getKey() {
        return key;
    }

    public String getValue() {
        return value;
    }

    public long getTtlMs() {
        return ttlMs;
    }
}
