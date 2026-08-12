package backend;

import org.junit.Assert;
import org.junit.Test;

import shared.CacheConfiguration;
import shared.CacheRequest;
import shared.CacheResponse;

public class CacheServiceTest {
    @Test
    public void putGetDelete() {
        CacheConfiguration config = new CacheConfiguration(3, 8, 60000L, 8080, 8081, "8", "11", "Java_FE8_BE11", 1);
        CacheService service = new CacheService(new CacheManager(config));
        CacheResponse put = service.execute(new CacheRequest("PUT", "user:1001", "Visvantha", 0L));
        Assert.assertEquals("SUCCESS", put.getStatus());
        CacheResponse get = service.execute(new CacheRequest("GET", "user:1001", null, 0L));
        Assert.assertEquals("Visvantha", get.getValue());
        CacheResponse del = service.execute(new CacheRequest("DELETE", "user:1001", null, 0L));
        Assert.assertEquals("SUCCESS", del.getStatus());
        Assert.assertEquals("NOT_FOUND", service.execute(new CacheRequest("GET", "user:1001", null, 0L)).getStatus());
    }
}
