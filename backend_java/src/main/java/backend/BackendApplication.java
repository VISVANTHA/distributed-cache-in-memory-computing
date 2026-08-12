package backend;

import java.io.File;

import shared.CacheConfiguration;

/**
 * Backend entry point for the distributed cache platform.
 */
public class BackendApplication {
    public static void main(String[] args) throws Exception {
        String configPath = args.length > 0 ? args[0] : "config/cache.properties";
        if (!new File(configPath).exists()) {
            throw new IllegalStateException("Missing config: " + configPath);
        }
        CacheConfiguration config = CacheConfiguration.load(configPath);
        CacheManager manager = new CacheManager(config);
        manager.initialize();
        manager.loadSampleData("data/sample-cache-data.json");
        CacheService service = new CacheService(manager);
        CacheApi api = new CacheApi(service);
        api.start(config.getBackendPort());
        System.out.println("Backend listening on http://127.0.0.1:" + config.getBackendPort());
        System.out.println("Health: http://127.0.0.1:" + config.getBackendPort() + "/health");
        System.out.println("Version: http://127.0.0.1:" + config.getBackendPort() + "/version");
    }
}
