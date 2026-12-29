
import java.util.*;

class CacheLL {

    // storage
    // eviction strategy
    private CacheStorage storage;
    private CacheEvictionStrategy evictionStrategy;

    public Cache(CacheStorage cacheStorage, CacheEvictionStrategy cacheEvictionStrategy){
        this.storage = cacheStorage;
        this.evictionStrategy = cacheEvictionStrategy;

    }

    public String get(String key) {
        String value = this.storage.get(key);

        // Update LRU order only if the key exists.
        if (value != null) {
            this.evictionStrategy.keyAccessed(key);
        }
        return value;
    }

    public void put(String key, String value) {

        if (this.storage.isFull() && this.storage.get(key) == null) {
            String keyToBeRemoved = this.evictionStrategy.evictKey();
            this.storage.remove(keyToBeRemoved);
        }
        this.storage.put(key, value);
        this.evictionStrategy.keyAccessed(key);

    }

}

interface CacheStorage {
    String get(String key);

    void put(String key, String value);

    void remove(String key);

    boolean isFull();
}

interface CacheEvictionStrategy {
    String evictKey();

    void keyAccessed(String key);
}

class InMemoryCacheStorage implements CacheStorage {

    private Map<String, String> map;
    private int capacity;

    public InMemoryCacheStorage(int capacity) {
        this.capacity = capacity;
        this.map = new HashMap<>();
    }

    @Override
    public String get(String key) {
        return this.map.get(key);
    }

    @Override
    public void put(String key, String value) {
        this.map.put(key, value);

    }

    @Override
    public void remove(String key) {
        this.map.remove(key);

    }

    @Override
    public boolean isFull() {
        return this.map.size() == this.capacity;
    }
}

class LRUEvictionStrategy implements CacheEvictionStrategy {

    // Maps each key to its node for O(1) average lookup.
    private Map<String, Node> nodeMap;

    // Least recently used node is near the head.
    // Most recently used node is near the tail.
    private Node head;
    private Node tail;

    // Doubly linked list node.
    private static class Node {
        String key;
        Node prev;
        Node next;

        Node(String key) {
            this.key = key;
        }
    }

    public LRUEvictionStrategy() {
        nodeMap = new HashMap<>();

        // Dummy nodes simplify insertion and removal.
        head = new Node(null);
        tail = new Node(null);

        head.next = tail;
        tail.prev = head;
    }

    @Override
    public String evictKey() {
        // The first real node is the least recently used.
        if (head.next == tail) {
            throw new IllegalStateException("No key to evict");
        }

        Node lruNode = head.next;
        removeNode(lruNode);
        nodeMap.remove(lruNode.key);

        return lruNode.key;
    }

    @Override
    public void keyAccessed(String key) {
        Node node = nodeMap.get(key);

        if (node != null) {
            // Move an existing key to the most-recently-used end.
            removeNode(node);
        } else {
            // Create a node for a newly inserted key.
            node = new Node(key);
            nodeMap.put(key, node);
        }

        addBeforeTail(node);
    }

    // Remove a node from its current position in O(1).
    private void removeNode(Node node) {
        node.prev.next = node.next;
        node.next.prev = node.prev;
    }

    // Insert a node at the most-recently-used end in O(1).
    private void addBeforeTail(Node node) {
        node.prev = tail.prev;
        node.next = tail;

        tail.prev.next = node;
        tail.prev = node;
    }    
}

public class LRUCache {
    public static void main(String args[]) {

        int capacity = 3;
        CacheStorage inMemoryStorage = new InMemoryCacheStorage(capacity);
        CacheEvictionStrategy lruEvictionStrategy = new LRUEvictionStrategy();

        Cache cache = new Cache(inMemoryStorage, lruEvictionStrategy);
        cache.put("1", "Apple");

    }
}