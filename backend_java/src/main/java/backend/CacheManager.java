package backend;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.json.JSONArray;
import org.json.JSONObject;

import cache.CachePolicy;
import cache.CacheStatistics;
import cache.CacheValue;
import cache.InMemoryStore;
import distribution.CacheNode;
import distribution.NodeRegistry;
import distribution.PartitionRouter;
import distribution.ReplicationManager;
import shared.CacheConfiguration;
import shared.CacheResponse;

/**
 * Orchestrates nodes, routing, replication, TTL, and eviction.
 */
public class CacheManager {
    private final CacheConfiguration config;
    private final NodeRegistry registry;
    private final PartitionRouter router;
    private final ReplicationManager replicationManager;
    private final CacheStatistics statistics;
    private final EvictionManager evictionManager;
    private final ExpirationManager expirationManager;
    private final CachePolicy policy;
    private boolean ready;

    public CacheManager(CacheConfiguration config) {
        this.config = config;
        this.registry = new NodeRegistry();
        this.statistics = new CacheStatistics();
        this.policy = new CachePolicy(config.getMaxEntries(), config.getDefaultTtlMs());
        this.evictionManager = new EvictionManager(policy, statistics);
        for (int i = 0; i < config.getNodeCount(); i++) {
            InMemoryStore store = new InMemoryStore(policy, statistics);
            registry.register(new CacheNode("node-" + (i + 1), store));
        }
        statistics.setNodeCount(registry.size());
        this.router = new PartitionRouter(registry);
        this.replicationManager = new ReplicationManager(router);
        this.expirationManager = new ExpirationManager(registry);
        this.ready = registry.size() > 0;
    }

    public void initialize() {
        ready = registry.size() > 0;
        statistics.setNodeCount(registry.size());
        statistics.setEntryCount(totalEntries());
    }

    public void loadSampleData(String path) throws Exception {
        File file = new File(path);
        if (!file.exists()) {
            return;
        }
        String text = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        JSONObject root = new JSONObject(text);
        JSONArray entries = root.optJSONArray("entries");
        if (entries == null) {
            return;
        }
        for (int i = 0; i < entries.length(); i++) {
            JSONObject e = entries.getJSONObject(i);
            put(e.getString("key"), e.getString("value"), config.getDefaultTtlMs());
        }
    }

    public CacheResponse put(String key, String value, long ttlMs) {
        long ttl = ttlMs > 0 ? ttlMs : config.getDefaultTtlMs();
        long now = System.currentTimeMillis();
        CacheValue cv = new CacheValue(value, now, ttl > 0 ? now + ttl : 0L, 1L);
        CacheNode primary = router.primaryFor(key);
        primary.put(key, cv);
        replicationManager.replicatePut(key, cv);
        statistics.setEntryCount(totalEntries());
        return CacheResponse.success(key, value, false);
    }

    public CacheResponse get(String key) {
        return get(key, false);
    }

    public CacheResponse get(String key, boolean forceReplica) {
        CacheValue value = replicationManager.readPreferPrimary(key, forceReplica);
        if (value == null || expirationManager.isExpired(value)) {
            return CacheResponse.notFound(key);
        }
        return CacheResponse.success(key, value.getValue(), true);
    }

    public CacheResponse delete(String key) {
        CacheNode primary = router.primaryFor(key);
        boolean removed = primary.delete(key);
        replicationManager.replicateDelete(key);
        statistics.setEntryCount(totalEntries());
        if (!removed) {
            return CacheResponse.notFound(key);
        }
        return CacheResponse.success(key, null, false);
    }

    public int totalEntries() {
        int total = 0;
        for (CacheNode node : registry.getNodes()) {
            total += node.size();
        }
        return total;
    }

    public boolean isReady() {
        return ready;
    }

    public CacheStatistics getStatistics() {
        statistics.setEntryCount(totalEntries());
        statistics.setNodeCount(registry.size());
        return statistics;
    }

    public NodeRegistry getRegistry() {
        return registry;
    }

    public PartitionRouter getRouter() {
        return router;
    }

    public ReplicationManager getReplicationManager() {
        return replicationManager;
    }

    public EvictionManager getEvictionManager() {
        return evictionManager;
    }

    public CacheConfiguration getConfig() {
        return config;
    }

    public CacheValue peekReplica(String key) {
        return router.replicaFor(key).getStore().getRaw(key);
    }

    public String primaryNodeId(String key) {
        return router.primaryFor(key).getId();
    }

    public String replicaNodeId(String key) {
        return router.replicaFor(key).getId();
    }
}
