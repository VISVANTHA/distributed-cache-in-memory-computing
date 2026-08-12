package backend;

import cache.CachePolicy;
import cache.CacheStatistics;

/**
 * Shared eviction policy coordinator.
 */
public class EvictionManager {
    private final CachePolicy policy;
    private final CacheStatistics statistics;

    public EvictionManager(CachePolicy policy, CacheStatistics statistics) {
        this.policy = policy;
        this.statistics = statistics;
    }

    public CachePolicy getPolicy() {
        return policy;
    }

    public boolean capacityExceeded(int totalEntries) {
        return policy.exceedsCapacity(totalEntries);
    }

    public long getEvictionCount() {
        return statistics.getEvictions();
    }
}
