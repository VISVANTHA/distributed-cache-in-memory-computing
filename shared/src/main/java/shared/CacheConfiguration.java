package shared;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Runtime cache platform configuration.
 */
public class CacheConfiguration {
    private final int nodeCount;
    private final int maxEntries;
    private final long defaultTtlMs;
    private final int backendPort;
    private final int frontendPort;
    private final String frontendJava;
    private final String backendJava;
    private final String branch;
    private final int replicationFactor;

    public CacheConfiguration(int nodeCount, int maxEntries, long defaultTtlMs,
                              int backendPort, int frontendPort,
                              String frontendJava, String backendJava, String branch,
                              int replicationFactor) {
        this.nodeCount = nodeCount;
        this.maxEntries = maxEntries;
        this.defaultTtlMs = defaultTtlMs;
        this.backendPort = backendPort;
        this.frontendPort = frontendPort;
        this.frontendJava = frontendJava;
        this.backendJava = backendJava;
        this.branch = branch;
        this.replicationFactor = replicationFactor;
    }

    public static CacheConfiguration load(String path) throws IOException {
        Properties props = new Properties();
        InputStream in = new FileInputStream(path);
        try {
            props.load(in);
        } finally {
            in.close();
        }
        return new CacheConfiguration(
                Integer.parseInt(props.getProperty("node.count", "3")),
                Integer.parseInt(props.getProperty("max.entries", "32")),
                Long.parseLong(props.getProperty("default.ttl.ms", "60000")),
                Integer.parseInt(props.getProperty("backend.port", "8080")),
                Integer.parseInt(props.getProperty("frontend.port", "8081")),
                props.getProperty("frontend.java", "8"),
                props.getProperty("backend.java", "11"),
                props.getProperty("branch", "Java_FE8_BE11"),
                Integer.parseInt(props.getProperty("replication.factor", "1")));
    }

    public int getNodeCount() {
        return nodeCount;
    }

    public int getMaxEntries() {
        return maxEntries;
    }

    public long getDefaultTtlMs() {
        return defaultTtlMs;
    }

    public int getBackendPort() {
        return backendPort;
    }

    public int getFrontendPort() {
        return frontendPort;
    }

    public String getFrontendJava() {
        return frontendJava;
    }

    public String getBackendJava() {
        return backendJava;
    }

    public String getBranch() {
        return branch;
    }

    public int getReplicationFactor() {
        return replicationFactor;
    }
}
