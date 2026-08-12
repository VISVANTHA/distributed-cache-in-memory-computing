package distribution;

import cache.CacheValue;
import cache.InMemoryStore;

/**
 * In-process cache node exposing PUT/GET/DELETE/CONTAINS.
 */
public class CacheNode {
    private final String id;
    private final InMemoryStore store;

    public CacheNode(String id, InMemoryStore store) {
        this.id = id;
        this.store = store;
    }

    public String getId() {
        return id;
    }

    public InMemoryStore getStore() {
        return store;
    }

    public void put(String key, CacheValue value) {
        store.put(key, value);
    }

    public CacheValue get(String key) {
        return store.get(key);
    }

    public boolean delete(String key) {
        return store.delete(key);
    }

    public boolean contains(String key) {
        return store.contains(key);
    }

    public void putReplica(String key, CacheValue value) {
        store.putReplica(key, value);
    }

    public boolean deleteReplica(String key) {
        return store.deleteQuiet(key);
    }

    public int size() {
        return store.size();
    }
}
