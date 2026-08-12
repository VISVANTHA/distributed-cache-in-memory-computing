package cache;

/**
 * Cache key wrapper.
 */
public class CacheKey {
    private final String key;

    public CacheKey(String key) {
        if (key == null || key.trim().isEmpty()) {
            throw new IllegalArgumentException("key required");
        }
        this.key = key;
    }

    public String getKey() {
        return key;
    }

    public int hashCode() {
        return key.hashCode();
    }

    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof CacheKey)) {
            return false;
        }
        return key.equals(((CacheKey) obj).key);
    }

    public String toString() {
        return key;
    }
}
