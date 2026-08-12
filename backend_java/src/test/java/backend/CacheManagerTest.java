package backend;

import org.junit.Assert;
import org.junit.Test;

import shared.CacheConfiguration;
import shared.CacheResponse;

public class CacheManagerTest {
    @Test
    public void initializesNodesAndStats() {
        CacheConfiguration config = new CacheConfiguration(3, 4, 60000L, 8080, 8081, "8", "11", "Java_FE8_BE11", 1);
        CacheManager manager = new CacheManager(config);
        manager.initialize();
        Assert.assertTrue(manager.isReady());
        Assert.assertEquals(3, manager.getRegistry().size());
        manager.put("k1", "v1", 0L);
        Assert.assertTrue(manager.getStatistics().getPuts() >= 1);
        CacheResponse get = manager.get("k1");
        Assert.assertEquals("v1", get.getValue());
    }
}
