package distribution;

/**
 * Consistent key -> primary node routing.
 */
public class PartitionRouter {
    private final NodeRegistry registry;

    public PartitionRouter(NodeRegistry registry) {
        this.registry = registry;
    }

    public int partitionFor(String key) {
        if (registry.size() == 0) {
            throw new IllegalStateException("no nodes registered");
        }
        int h = key.hashCode();
        if (h == Integer.MIN_VALUE) {
            h = 0;
        }
        return Math.abs(h) % registry.size();
    }

    public CacheNode primaryFor(String key) {
        return registry.get(partitionFor(key));
    }

    public CacheNode replicaFor(String key) {
        if (registry.size() < 2) {
            return primaryFor(key);
        }
        int primary = partitionFor(key);
        int replica = (primary + 1) % registry.size();
        return registry.get(replica);
    }
}
