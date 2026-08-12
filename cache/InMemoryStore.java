package cache;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Minimal in-memory LRU-aware store.
 */
public class InMemoryStore {
    private final LinkedHashMap<String, CacheValue> map =
            new LinkedHashMap<String, CacheValue>(16, 0.75f, true);
    private final CachePolicy policy;
    private final CacheStatistics statistics;

    public InMemoryStore(CachePolicy policy, CacheStatistics statistics) {
        this.policy = policy;
        this.statistics = statistics;
    }

    public synchronized void put(String key, CacheValue value) {
        map.put(key, value);
        evictIfNeeded();
        statistics.recordPut();
        statistics.setEntryCount(map.size());
    }

    public synchronized CacheValue get(String key) {
        statistics.recordGet();
        CacheValue value = map.get(key);
        long now = System.currentTimeMillis();
        if (value == null) {
            statistics.recordMiss();
            return null;
        }
        if (value.isExpired(now)) {
            map.remove(key);
            statistics.recordMiss();
            statistics.setEntryCount(map.size());
            return null;
        }
        value.touch(now);
        statistics.recordHit();
        return value;
    }

    public synchronized boolean delete(String key) {
        statistics.recordDelete();
        boolean removed = map.remove(key) != null;
        statistics.setEntryCount(map.size());
        return removed;
    }

    public synchronized boolean contains(String key) {
        CacheValue value = map.get(key);
        if (value == null) {
            return false;
        }
        if (value.isExpired(System.currentTimeMillis())) {
            map.remove(key);
            statistics.setEntryCount(map.size());
            return false;
        }
        return true;
    }

    public synchronized void clear() {
        map.clear();
        statistics.setEntryCount(0);
    }

    public synchronized int size() {
        return map.size();
    }

    public synchronized CacheValue getRaw(String key) {
        return map.get(key);
    }

    public synchronized void putReplica(String key, CacheValue value) {
        map.put(key, value);
        evictIfNeeded();
        statistics.setEntryCount(map.size());
    }

    public synchronized boolean deleteQuiet(String key) {
        boolean removed = map.remove(key) != null;
        statistics.setEntryCount(map.size());
        return removed;
    }

    private void evictIfNeeded() {
        while (policy.exceedsCapacity(map.size())) {
            Iterator<Map.Entry<String, CacheValue>> it = map.entrySet().iterator();
            if (!it.hasNext()) {
                break;
            }
            it.next();
            it.remove();
            statistics.recordEviction();
        }
        statistics.setEntryCount(map.size());
    }
}
