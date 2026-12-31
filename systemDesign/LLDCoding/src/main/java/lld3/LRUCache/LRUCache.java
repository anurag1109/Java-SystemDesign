
import java.util.*;

// The core requirement is to build a cache that:

// Stores a value under a key.
// Returns the value when that key is requested.
// Has a fixed capacity.
// When full and asked to store a new key, removes the least recently used (LRU) entry first.
// Treats both a successful get and a put as use, making that key the most recently used.

// In LRUCache.java, those responsibilities are split into classes to demonstrate separation of concerns and the Strategy pattern:

// Cache coordinates reads, writes, and eviction.
// CacheStorage / InMemoryCacheStorage store and retrieve key/value pairs.
// CacheEvictionStrategy / LRUEvictionStrategy track usage order and choose which key to evict.
// Node is an internal building block for the LRU doubly linked list.
// main just demonstrates using the cache.

//--------------------------------------------------------------------------------------------------------------------------------
/**
 * Coordinates cache storage with a replaceable eviction policy.
 *
 * The storage owns key/value data, while the eviction strategy tracks which
 * key should be removed when the storage reaches capacity. Keeping these
 * responsibilities separate allows the policy to be changed independently
 * of the storage implementation.
 */

// this is a kind of manager managing cache, user will have knowledge to it
// only, he will call only this, this will manage all the flow internally
class Cache {

    // Stores cached values; the strategy separately tracks access recency.
    private CacheStorage storage;
    private CacheEvictionStrategy evictionStrategy;

    public Cache(CacheStorage cacheStorage, CacheEvictionStrategy cacheEvictionStrategy) {
        this.storage = cacheStorage;
        this.evictionStrategy = cacheEvictionStrategy;
    }

    /**
     * Returns the value for a key, or null when the key is not cached.
     * A successful read counts as an access and makes the key most recently used.
     */
    public String get(String key) {
        String value = this.storage.get(key);

        // Update LRU order only if the key exists.
        if (value != null) {
            this.evictionStrategy.keyAccessed(key);
        }
        return value;
    }

    /**
     * Inserts or replaces a value. If adding a new key would exceed capacity,
     * evicts the least recently used key first. Replacing an existing key does
     * not require eviction, but still makes that key the most recently used.
     */
    public void put(String key, String value) {

        if (this.storage.isFull() && this.storage.get(key) == null) {
            String keyToBeRemoved = this.evictionStrategy.evictKey();
            this.storage.remove(keyToBeRemoved);
        }
        this.storage.put(key, value);
        this.evictionStrategy.keyAccessed(key);

    }

    // Prints entries from least recently used to most recently used.
    public void printCache() {
        System.out.println("Cache contents (LRU -> MRU):");
        for (String key : this.evictionStrategy.getKeysLeastToMostRecentlyUsed()) {
            System.out.println(key + " = " + this.storage.get(key));
        }
    }

}

/**
 * Abstraction for key/value storage used by the cache.
 * The cache relies on this contract without depending on a particular
 * storage mechanism.
 */
interface CacheStorage {
    String get(String key);

    void put(String key, String value);

    void remove(String key);

    boolean isFull();
}

/**
 * Policy contract for tracking key usage and selecting a key for eviction.
 */
interface CacheEvictionStrategy {
    String evictKey();

    void keyAccessed(String key);

    List<String> getKeysLeastToMostRecentlyUsed();
}

/**
 * Simple in-memory implementation of CacheStorage backed by a HashMap.
 * This has nothing to do with ordering, it just stong the key and it value
 */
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

/**
 * Least Recently Used (LRU) policy.
 *
 * A hash map locates each key's list node, and a doubly linked list records
 * access order: the least recently used entry is next to head, and the most
 * recently used entry is next to tail. This allows access updates and
 * eviction in O(1) average time.
 */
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

        // Sentinel nodes avoid special cases when the list is empty or has one entry.
        head = new Node(null);
        tail = new Node(null);

        head.next = tail;
        tail.prev = head;
    }

    @Override
    public String evictKey() {
        // Remove the node closest to head, which represents the oldest access.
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
            // Unlink an existing entry so it can be moved to the MRU end.
            removeNode(node);
        } else {
            // Track a newly inserted cache key.
            node = new Node(key);
            nodeMap.put(key, node);
        }

        addBeforeTail(node);
    }

    // Q - but why dont you loop cachestorage direcly?
    // Because the storage knows what’s cached, but the LRU strategy knows
    // the order of use. A HashMap doesn’t preserve LRU order, so looping over it
    // could print entries in an arbitrary order. The current approach gets keys in
    // LRU-to-MRU order from the strategy, then looks up each value in storage.
    @Override
    public List<String> getKeysLeastToMostRecentlyUsed() {
        List<String> keys = new ArrayList<>();
        Node current = head.next;

        while (current != tail) {
            keys.add(current.key);
            current = current.next;
        }

        return keys;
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

/**
 * Runnable example demonstrating construction and use of the LRU cache.
 */
public class LRUCache {
    public static void main(String args[]) {

        int capacity = 3;
        CacheStorage inMemoryStorage = new InMemoryCacheStorage(capacity);
        CacheEvictionStrategy lruEvictionStrategy = new LRUEvictionStrategy();

        Cache cache = new Cache(inMemoryStorage, lruEvictionStrategy);
        cache.put("1", "Apple");
        cache.put("2", "Banana");
        cache.put("3", "Orange");
        cache.get("1");
        cache.put("4", "Grapes");

        cache.printCache();

    }
}

// They’re HashMaps for different jobs:

// In InMemoryCacheStorage, the map stores the actual data : key → value
// (for example, "1" → "Apple").
// // In LRUEvictionStrategy, nodeMap stores key → linked-list node. It lets the
// strategy find a key’s position quickly so it can move it to the
// most-recently-used end or evict the least-recently-used one.