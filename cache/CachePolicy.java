package cache;

/**
 * Shared capacity / eviction policy.
 */
public class CachePolicy {
    private final int maxEntries;
    private final long defaultTtlMs;

    public CachePolicy(int maxEntries, long defaultTtlMs) {
        this.maxEntries = Math.max(1, maxEntries);
        this.defaultTtlMs = Math.max(0L, defaultTtlMs);
    }

    public int getMaxEntries() {
        return maxEntries;
    }

    public long getDefaultTtlMs() {
        return defaultTtlMs;
    }

    public boolean exceedsCapacity(int size) {
        return size > maxEntries;
    }
}
