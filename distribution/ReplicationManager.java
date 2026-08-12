package distribution;

import cache.CacheValue;

/**
 * Minimal primary/replica replication.
 */
public class ReplicationManager {
    private final PartitionRouter router;

    public ReplicationManager(PartitionRouter router) {
        this.router = router;
    }

    public void replicatePut(String key, CacheValue value) {
        CacheNode primary = router.primaryFor(key);
        CacheNode replica = router.replicaFor(key);
        if (replica != primary) {
            replica.putReplica(key, value);
        }
    }

    public void replicateDelete(String key) {
        CacheNode primary = router.primaryFor(key);
        CacheNode replica = router.replicaFor(key);
        if (replica != primary) {
            replica.deleteReplica(key);
        }
    }

    public CacheValue readPreferPrimary(String key, boolean forceReplica) {
        if (forceReplica) {
            return router.replicaFor(key).get(key);
        }
        CacheValue value = router.primaryFor(key).get(key);
        if (value != null) {
            return value;
        }
        CacheNode replica = router.replicaFor(key);
        if (replica != router.primaryFor(key)) {
            return replica.get(key);
        }
        return null;
    }
}
