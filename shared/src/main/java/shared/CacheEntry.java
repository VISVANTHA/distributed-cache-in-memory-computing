package shared;

/**
 * Shared cache entry representation.
 */
public class CacheEntry {
    private final String key;
    private final String value;
    private final long createdAt;
    private final long expiresAt;
    private final long revision;

    public CacheEntry(String key, String value, long createdAt, long expiresAt, long revision) {
        this.key = key;
        this.value = value;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.revision = revision;
    }

    public static CacheEntry of(String key, String value, long ttlMs) {
        long now = System.currentTimeMillis();
        long expires = ttlMs > 0 ? now + ttlMs : 0L;
        return new CacheEntry(key, value, now, expires, 1L);
    }

    public String getKey() {
        return key;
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

    public boolean isExpired(long now) {
        return expiresAt > 0L && now >= expiresAt;
    }
}
