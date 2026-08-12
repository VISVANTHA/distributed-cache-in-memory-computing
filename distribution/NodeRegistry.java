package distribution;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Registry of in-process cache nodes.
 */
public class NodeRegistry {
    private final List<CacheNode> nodes = new ArrayList<CacheNode>();

    public void register(CacheNode node) {
        nodes.add(node);
    }

    public List<CacheNode> getNodes() {
        return Collections.unmodifiableList(nodes);
    }

    public int size() {
        return nodes.size();
    }

    public CacheNode get(int index) {
        return nodes.get(index);
    }
}
