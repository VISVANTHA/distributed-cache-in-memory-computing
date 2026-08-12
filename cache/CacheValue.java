package cache;

/**
 * Cache value with optional expiration metadata.
 */
public class CacheValue {
    private final String value;
    private final long createdAt;
    private final long expiresAt;
    private final long revision;
    private long lastAccessAt;

    public CacheValue(String value, long createdAt, long expiresAt, long revision) {
        this.value = value;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.revision = revision;
        this.lastAccessAt = createdAt;
    }

    public String getValue() {
        return value;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    public long getRevision() {
        return revision;
    }

    public long getLastAccessAt() {
        return lastAccessAt;
    }

    public void touch(long now) {
        this.lastAccessAt = now;
    }

    public boolean isExpired(long now) {
        return expiresAt > 0L && now >= expiresAt;
    }
}
