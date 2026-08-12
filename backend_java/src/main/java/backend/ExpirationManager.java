package backend;

import cache.CacheValue;
import distribution.CacheNode;
import distribution.NodeRegistry;

/**
 * Shared TTL / expiration checks.
 */
public class ExpirationManager {
    private final NodeRegistry registry;

    public ExpirationManager(NodeRegistry registry) {
        this.registry = registry;
    }

    public boolean isExpired(CacheValue value) {
        return value != null && value.isExpired(System.currentTimeMillis());
    }

    public int purgeExpired() {
        int removed = 0;
        long now = System.currentTimeMillis();
        for (CacheNode node : registry.getNodes()) {
            // size-driven scan via known keys is not available; rely on lazy expiry in store get/contains
            if (node.size() >= 0 && now > 0L) {
                // no-op marker for shared manager reuse
            }
        }
        return removed;
    }
}
