package backend;

import shared.CacheRequest;
import shared.CacheResponse;

/**
 * Validates and executes cache operations.
 */
public class CacheService {
    private final CacheManager manager;

    public CacheService(CacheManager manager) {
        this.manager = manager;
    }

    public CacheResponse execute(CacheRequest request) {
        if (request == null || request.getOperation() == null) {
            return CacheResponse.error("invalid request");
        }
        String op = request.getOperation().toUpperCase();
        if ("PUT".equals(op)) {
            if (request.getKey() == null || request.getValue() == null) {
                return CacheResponse.error("key and value required");
            }
            return manager.put(request.getKey(), request.getValue(), request.getTtlMs());
        }
        if ("GET".equals(op)) {
            if (request.getKey() == null) {
                return CacheResponse.error("key required");
            }
            return manager.get(request.getKey());
        }
        if ("DELETE".equals(op)) {
            if (request.getKey() == null) {
                return CacheResponse.error("key required");
            }
            return manager.delete(request.getKey());
        }
        return CacheResponse.error("unsupported operation");
    }

    public CacheManager getManager() {
        return manager;
    }
}
