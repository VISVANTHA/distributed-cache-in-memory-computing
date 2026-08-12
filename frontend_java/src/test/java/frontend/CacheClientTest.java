package frontend;

import org.junit.Assert;
import org.junit.Test;

public class CacheClientTest {
    @Test
    public void normalizesBaseUrl() {
        CacheClient client = new CacheClient("http://127.0.0.1:8080/");
        Assert.assertEquals("http://127.0.0.1:8080", client.getBaseUrl());
    }
}
