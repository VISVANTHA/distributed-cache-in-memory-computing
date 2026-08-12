package backend;

import org.junit.Assert;
import org.junit.Test;

import cache.CachePolicy;
import cache.CacheStatistics;
import cache.InMemoryStore;
import distribution.CacheNode;
import distribution.NodeRegistry;
import distribution.PartitionRouter;

public class PartitionRouterTest {
    @Test
    public void routesConsistently() {
        NodeRegistry registry = new NodeRegistry();
        CacheStatistics stats = new CacheStatistics();
        CachePolicy policy = new CachePolicy(8, 1000L);
        for (int i = 0; i < 3; i++) {
            registry.register(new CacheNode("node-" + i, new InMemoryStore(policy, stats)));
        }
        PartitionRouter router = new PartitionRouter(registry);
        String key = "user:1001";
        int p1 = router.partitionFor(key);
        int p2 = router.partitionFor(key);
        Assert.assertEquals(p1, p2);
        Assert.assertEquals(router.primaryFor(key).getId(), router.primaryFor(key).getId());
    }
}
