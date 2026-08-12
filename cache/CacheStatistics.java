package cache;

import java.util.concurrent.atomic.AtomicLong;

import org.json.JSONObject;

/**
 * Shared cache statistics counters.
 */
public class CacheStatistics {
    private final AtomicLong hits = new AtomicLong(0L);
    private final AtomicLong misses = new AtomicLong(0L);
    private final AtomicLong puts = new AtomicLong(0L);
    private final AtomicLong gets = new AtomicLong(0L);
    private final AtomicLong deletes = new AtomicLong(0L);
    private final AtomicLong evictions = new AtomicLong(0L);
    private volatile int entryCount;
    private volatile int nodeCount;

    public void recordHit() {
        hits.incrementAndGet();
    }

    public void recordMiss() {
        misses.incrementAndGet();
    }

    public void recordPut() {
        puts.incrementAndGet();
    }

    public void recordGet() {
        gets.incrementAndGet();
    }

    public void recordDelete() {
        deletes.incrementAndGet();
    }

    public void recordEviction() {
        evictions.incrementAndGet();
    }

    public void setEntryCount(int entryCount) {
        this.entryCount = entryCount;
    }

    public void setNodeCount(int nodeCount) {
        this.nodeCount = nodeCount;
    }

    public long getHits() {
        return hits.get();
    }

    public long getMisses() {
        return misses.get();
    }

    public long getPuts() {
        return puts.get();
    }

    public long getGets() {
        return gets.get();
    }

    public long getDeletes() {
        return deletes.get();
    }

    public long getEvictions() {
        return evictions.get();
    }

    public int getEntryCount() {
        return entryCount;
    }

    public int getNodeCount() {
        return nodeCount;
    }

    public JSONObject toJson() {
        JSONObject json = new JSONObject();
        json.put("hit_count", hits.get());
        json.put("miss_count", misses.get());
        json.put("put_count", puts.get());
        json.put("get_count", gets.get());
        json.put("delete_count", deletes.get());
        json.put("eviction_count", evictions.get());
        json.put("entry_count", entryCount);
        json.put("node_count", nodeCount);
        return json;
    }
}
