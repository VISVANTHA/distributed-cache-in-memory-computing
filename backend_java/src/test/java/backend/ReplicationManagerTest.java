package backend;

import org.junit.Assert;
import org.junit.Test;

import cache.CachePolicy;
import cache.CacheStatistics;
import cache.CacheValue;
import cache.InMemoryStore;
import distribution.CacheNode;
import distribution.NodeRegistry;
import distribution.PartitionRouter;
import distribution.ReplicationManager;

public class ReplicationManagerTest {
    @Test
    public void replicatesPutAndDelete() {
        NodeRegistry registry = new NodeRegistry();
        CacheStatistics stats = new CacheStatistics();
        CachePolicy policy = new CachePolicy(8, 1000L);
        for (int i = 0; i < 3; i++) {
            registry.register(new CacheNode("node-" + i, new InMemoryStore(policy, stats)));
        }
        PartitionRouter router = new PartitionRouter(registry);
        ReplicationManager replication = new ReplicationManager(router);
        String key = "session:3001";
        CacheValue value = new CacheValue("active", System.currentTimeMillis(), 0L, 1L);
        router.primaryFor(key).put(key, value);
        replication.replicatePut(key, value);
        CacheNode replica = router.replicaFor(key);
        Assert.assertNotNull(replica.getStore().getRaw(key));
        replication.replicateDelete(key);
        Assert.assertNull(replica.getStore().getRaw(key));
    }
}
