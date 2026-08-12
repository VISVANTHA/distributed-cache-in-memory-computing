package shared;

import org.junit.Assert;
import org.junit.Test;

public class CacheEntryTest {
    @Test
    public void createsEntryWithTtl() {
        CacheEntry entry = CacheEntry.of("user:1001", "Visvantha", 1000L);
        Assert.assertEquals("user:1001", entry.getKey());
        Assert.assertEquals("Visvantha", entry.getValue());
        Assert.assertTrue(entry.getExpiresAt() > entry.getCreatedAt());
        Assert.assertFalse(entry.isExpired(entry.getCreatedAt()));
        Assert.assertTrue(entry.isExpired(entry.getExpiresAt() + 1));
    }

    @Test
    public void versionInfoJson() {
        VersionInfo info = new VersionInfo("8", "11", "Java_FE8_BE11", "ready");
        Assert.assertEquals("8", info.toJson().getString("frontend_java"));
        Assert.assertEquals("11", info.toJson().getString("backend_java"));
        Assert.assertEquals("Java_FE8_BE11", info.toJson().getString("branch"));
        Assert.assertEquals("ready", info.toJson().getString("cache"));
    }
}
