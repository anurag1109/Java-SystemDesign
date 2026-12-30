# LRU Cache: Beginner-Friendly Design Walkthrough

This guide explains [`LRUCache.java`](LRUCache.java), including the idea behind LRU, why the implementation combines a map and a doubly linked list, and issues in the current source. The guide describes the intended design, but the source as currently written has a class/constructor naming mismatch that prevents compilation; see the code review sections.

## First: What does LRU mean?

**LRU** means **Least Recently Used**. A cache keeps a limited number of values so reads can be fast. When the cache is full and must make room, LRU removes the item that has gone the longest without being used.

Imagine a cache that can hold three items. Items are listed from least recently used to most recently used:

```text
LRU (evict next)                       MRU (used most recently)
     A  <->  B  <->  C
```

If `A` is accessed, it becomes the most recently used:

```text
     B  <->  C  <->  A
```

If a new item `D` is inserted while full, evict `B`, the leftmost/least recently used item:

```text
     C  <->  A  <->  D
```

The cache must track **recency of successful use**, not just insertion order. In this code, a successful `get` and every `put` count as an access.

## 1. Problem Understanding

We want a key/value cache with a maximum capacity. It should support:

- `get(key)`: return the value if present and mark the key recently used.
- `put(key, value)`: insert/update the value and mark the key recently used.
- When inserting a new key while full, remove the least recently used key.

### Requirements

| Type           | Requirement / assumption in this implementation              |
| -------------- | ------------------------------------------------------------ |
| Functional     | Store string keys and string values in memory.               |
| Functional     | Return a value by key.                                       |
| Functional     | Update recency after successful `get` and after `put`.       |
| Functional     | Evict an LRU key if a new insertion exceeds capacity.        |
| Functional     | Allow storage and eviction policy to be supplied to a cache. |
| Non-functional | Aim for average O(1) `get`, `put`, and eviction bookkeeping. |
| Assumption     | Single-threaded use; no synchronization is present.          |
| Assumption     | Cache capacity is positive; the code does not validate this. |

The project has two independent concerns: where key/value data lives (`CacheStorage`) and which key should be evicted (`CacheEvictionStrategy`). The `Cache` class is intended to coordinate those concerns.

## 2. Requirement Analysis

Translate the behavior into data needs:

1. Fast lookup by key → a hash map.
2. Ability to find the oldest access → maintain a recency order.
3. Move any accessed key to newest quickly → a doubly linked list, because a node can be removed from the middle in O(1) when its links are known.
4. Find the oldest key quickly → keep LRU at the head of the list.
5. Keep the policy replaceable → `CacheEvictionStrategy` interface.
6. Keep storage replaceable → `CacheStorage` interface.
7. Coordinate insertion, eviction, and recency updates → intended `Cache` class.

Class-discovery heuristic: identify each piece of state and ask who owns it. The map of values belongs to storage. The ordering of keys belongs to the eviction strategy. The decision of when to ask the strategy to evict belongs to the cache coordinator.

## 3. Design Thinking & Approach

### Why not use only a map?

A hash map answers “what value belongs to this key?” quickly, but it does not tell us which key was least recently used. A map also has no stable ordering based on access.

### Why not use only a list?

A linked list can maintain order, but finding a key in it requires scanning O(n) nodes. A cache `get` needs fast key lookup.

### Why combine a map and doubly linked list?

The eviction strategy’s `nodeMap` maps each key to its list node. That lets it find a node in average O(1). The doubly linked list stores order. Because a node has both `prev` and `next`, it can be unlinked and moved to the newest end in O(1).

```text
nodeMap:  "A" -> node A,  "B" -> node B,  "C" -> node C

head <-> [A] <-> [B] <-> [C] <-> tail
         oldest                   newest
```

The `head` and `tail` nodes are sentinels (dummy nodes). They do not represent cache keys. They make insertion and removal easier because the first and last real nodes always have neighboring nodes.

## 4. Class-by-Class Explanation

### `CacheLL` (apparently intended to be `Cache`)

The intended responsibility is to coordinate storage and eviction. Its `get` and `put` methods are the user-facing cache operations.

### `CacheStorage`

An interface defining value storage operations: `get`, `put`, `remove`, and `isFull`. It hides the storage implementation from the coordinator. A database-backed or bounded storage implementation could later replace the in-memory one if its behavior matched the interface.

### `CacheEvictionStrategy`

An interface defining `evictKey()` and `keyAccessed(key)`. This is a policy boundary: the cache asks for a victim without needing to know how that victim was selected. LRU is one strategy; FIFO or LFU could be other implementations.

### `InMemoryCacheStorage`

Stores key/value pairs in `HashMap<String, String>` and remembers a capacity. `get`, `put`, and `remove` delegate to the map. `isFull()` compares the map size to capacity.

This class owns values, not recency. It doesn’t know that LRU exists. Improvements: fields should be `private final`, capacity should be validated, and `isFull()` should be `size >= capacity` defensively.

### `LRUEvictionStrategy`

Tracks key recency using:

- `nodeMap`: key → corresponding list node.
- `head`: sentinel before the least recently used key.
- `tail`: sentinel after the most recently used key.
- private static `Node`: holds a key and neighboring nodes.

`evictKey()` removes and returns the first real node (`head.next`). `keyAccessed(key)` either removes the existing node from its old position or creates a new node, then adds it immediately before `tail` (the newest position).

This class owns recency policy, but not cached values. That separation is useful, but it creates a coordination invariant: every stored key must also have exactly one node in the strategy, and every strategy node should correspond to a stored key.

### `Node`

A private nested implementation detail. It stores a key, a `prev` pointer, and a `next` pointer. It is private because no code outside `LRUEvictionStrategy` should manipulate list links directly.

### `LRUCache.main`

Creates capacity 3, storage, and an LRU strategy, then attempts to create the coordinator and put `"1" -> "Apple"`. It is only a tiny smoke/demo entry point; it does not demonstrate eviction. It also uses raw `Cache` type, which should be parameterized or simply use `Cache` if the class remains string-only.

## 5. Code Explanation: Method-by-Method

### Intended `Cache.get(key)`

1. Ask storage for the value.
2. If the value is non-null, tell the strategy the key was accessed.
3. Return the value.

This means only successful gets update recency. If null is a valid stored value, the implementation cannot distinguish “missing” from “present with null”; storing null should be prohibited or presence should be checked separately.

### Intended `Cache.put(key, value)`

```java
if (storage.isFull() && storage.get(key) == null) {
    String victim = evictionStrategy.evictKey();
    storage.remove(victim);
}
storage.put(key, value);
evictionStrategy.keyAccessed(key);
```

The second part of the condition prevents an update to an existing key from unnecessarily evicting a different entry. Then the new value is stored and the key becomes most recently used.

Important ordering: the policy removes the victim from its own list/map inside `evictKey`; the coordinator then removes that key’s value from storage. These two structures must stay in sync.

### `InMemoryCacheStorage` methods

- `get`: returns `map.get(key)`. Average O(1).
- `put`: inserts or replaces a value. Average O(1).
- `remove`: deletes a key. Average O(1).
- `isFull`: checks if map size is exactly capacity.

### `LRUEvictionStrategy.evictKey()`

If `head.next == tail`, there are no real nodes, so it throws. Otherwise, `head.next` is the oldest key. It unlinks that node, removes the key from `nodeMap`, and returns the key for storage removal.

### `LRUEvictionStrategy.keyAccessed(key)`

- If `nodeMap` contains the key, unlink its node from the current position.
- Otherwise create a node and add it to the map.
- Insert the node before `tail`.

So calling it means “this key is now most recently used,” whether it is new or already present.

### `removeNode(node)`

Reconnects the node’s neighbors: `node.prev.next = node.next` and `node.next.prev = node.prev`. Since the node directly knows both neighbors, there is no search. This is O(1).

### `addBeforeTail(node)`

Links the node between the current last real node and the tail sentinel. This makes it the most recently used item. This is also O(1).

### One full example

Capacity is 3. Start empty:

```text
head <-> tail
```

After `put(A)`, `put(B)`, `put(C)`:

```text
head <-> A <-> B <-> C <-> tail
         LRU             MRU
```

After `get(A)`, `A` moves to newest:

```text
head <-> B <-> C <-> A <-> tail
         LRU             MRU
```

Then `put(D)` sees storage full and `D` is new. Strategy evicts `B`; storage removes `B`; then `D` is stored and recorded as newest:

```text
head <-> C <-> A <-> D <-> tail
         LRU             MRU
```

If `put(C, newValue)` happens while full, `C` already exists. No one is evicted; its value is updated and C moves to MRU.

## 6. OOP Concepts & SOLID Principles

### OOP

- **Encapsulation:** Map and linked-list pointers are private to their owners. Callers interact through operations rather than editing structures.
- **Abstraction:** `CacheStorage` and `CacheEvictionStrategy` expose only the operations the coordinator needs.
- **Inheritance:** No class inheritance is used. Interfaces are implemented by concrete classes, which is interface realization rather than class inheritance.
- **Polymorphism:** The coordinator stores dependencies by interface type. It can call `storage.get` or `evictionStrategy.keyAccessed` without knowing the concrete implementation.

### SOLID

- **Single Responsibility:** Storage owns values; eviction strategy owns recency; cache coordinates them. This separation is the design’s strongest point. `LRUEvictionStrategy` owns both map and list because both together implement one recency responsibility.
- **Open/Closed:** Another eviction policy can implement `CacheEvictionStrategy` without changing the intended cache coordinator. Another storage backend can implement `CacheStorage`.
- **Liskov Substitution:** Implementations should preserve interface behavior. For example, any storage must reliably support `get/remove/put/isFull`; any strategy must return an existing tracked victim and update recency consistently. The interfaces don’t document these contracts yet.
- **Interface Segregation:** Both interfaces are small and focused, which is good.
- **Dependency Inversion:** The intended `Cache` depends on storage and policy abstractions, not directly on `HashMap` or LRU list details. The `main` method still wires concrete implementations, which is appropriate for a composition/startup point.

## 7. Design Patterns

### Strategy pattern

`CacheEvictionStrategy` with `LRUEvictionStrategy` is the Strategy pattern. The cache delegates eviction choices and access tracking to a replaceable policy. This is useful if a product needs FIFO, LFU, or another policy without rewriting the storage/coordinator.

### No other pattern needed

The combination of a hash map and doubly linked list is a common data-structure technique, not itself a GoF design pattern. There is no Singleton, Factory, or Observer pattern in this source.

## 8. Class Relationships & UML

```mermaid
classDiagram
    class Cache {
        -CacheStorage storage
        -CacheEvictionStrategy evictionStrategy
        +get(String) String
        +put(String, String) void
    }
    class CacheStorage {
        <<interface>>
        +get(String) String
        +put(String, String) void
        +remove(String) void
        +isFull() boolean
    }
    class CacheEvictionStrategy {
        <<interface>>
        +evictKey() String
        +keyAccessed(String) void
    }
    class InMemoryCacheStorage
    class LRUEvictionStrategy {
        -Map nodeMap
        -Node head
        -Node tail
    }
    class Node {
        -String key
        -Node prev
        -Node next
    }
    Cache --> CacheStorage : delegates storage
    Cache --> CacheEvictionStrategy : delegates recency/eviction
    CacheStorage <|.. InMemoryCacheStorage
    CacheEvictionStrategy <|.. LRUEvictionStrategy
    LRUEvictionStrategy *-- Node : links nodes
```

The `Cache` has references to its collaborators (aggregation/association). Implementations realize interfaces. `LRUEvictionStrategy` composes its list from `Node` objects. There is no inheritance relationship between the cache and the policy.

In the actual source diagram, the coordinator is declared `CacheLL`; the diagram uses the intended name `Cache`, which must be corrected in code for consistency and compilation.

## 9. Execution Flow

1. `main` sets capacity to 3.
2. It creates `InMemoryCacheStorage(3)` and `LRUEvictionStrategy()`.
3. It should construct the cache coordinator with both dependencies. This currently fails because `Cache` is not declared consistently with `CacheLL`.
4. Intended: `cache.put("1", "Apple")` asks storage whether it is full. It is not, so no eviction happens.
5. Storage records the mapping; strategy creates a node for key `"1"` and places it at MRU (the tail end).
6. Later, `get("1")` would read `Apple` from storage, then move key `"1"` to MRU. With only one entry, its position does not visibly change.
7. When full and a new key is put, coordinator asks the strategy for the oldest key, removes it from storage, inserts the new mapping, then marks the new key as most recent.

## 10. Design Alternatives & Trade-offs

| Choice             | Current approach             | Alternative and trade-off                                                                                                                                                                    |
| ------------------ | ---------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Recency data       | HashMap + doubly linked list | A timestamp per key requires finding the minimum timestamp on eviction, usually O(n), unless an additional index is maintained.                                                              |
| Ordering list      | Doubly linked list           | Array/list can shift elements on moves/removal, usually O(n). Linked nodes allow O(1) movement when node is known.                                                                           |
| Sentinels          | Dummy head and tail          | Null head/tail checks can save two nodes but add edge-case branches for empty and one-item cases. Sentinels simplify pointer logic.                                                          |
| Values             | `String -> String`           | Generics (`Cache<K,V>`) support more types but add type parameters and more complex strategy interfaces.                                                                                     |
| Strategy ownership | Separate policy object       | Put map and list directly inside cache for less indirection. That is simpler for an LRU-only cache but harder to swap policies.                                                              |
| Concurrency        | No synchronization           | Locks or concurrent structures are required if multiple threads access the cache. A concurrent cache needs atomic coordination across storage and recency, not merely a `ConcurrentHashMap`. |

## 11. Extensibility & Future Requirements

- **Different eviction policy:** Implement `CacheEvictionStrategy` with FIFO/LFU. Be explicit about whether reads update the policy; for FIFO they generally do not.
- **Generic keys and values:** Change `Cache` and storage to `Cache<K,V>`, and the strategy to track `K`. This removes string-only restrictions.
- **Time-to-live:** Add expiration metadata and check expiration on reads/writes. TTL is separate from LRU; one cache may need both policies.
- **Metrics:** Count hits, misses, and evictions in the coordinator or a metrics collaborator.
- **Persistent/distributed backing store:** Implement a suitable storage abstraction, but note a single-process linked-list strategy cannot coordinate recency across multiple cache servers by itself.
- **Multiple threads:** Synchronize the compound actions (`get + recency update`, and `evict + remove + insert + recency update`) so storage and policy cannot diverge.
- **Capacity changes:** Add a method that validates a new capacity and repeatedly evicts until size fits. Current capacity is fixed after construction.

## 12. Interview Perspective

### “What does LRU mean?”

It evicts the item that has not been accessed for the longest time. Each successful get and each put updates recency; the oldest item is removed when a new key needs space.

### “Why a map and a doubly linked list?”

The map finds a key’s node in average O(1), while the list keeps recency order and supports O(1) removal/move when the node is known. The combination makes get, put, and eviction bookkeeping average O(1).

### “What is the Strategy pattern here?”

`Cache` delegates victim selection and access notifications through `CacheEvictionStrategy`. `LRUEvictionStrategy` is one replaceable policy implementation. Storage is separately abstracted through `CacheStorage`.

### “What happens when updating an existing key in a full cache?”

The code checks `storage.get(key) == null` before evicting. Existing keys are updated without evicting another entry, then moved to most-recently-used position.

### “What are the complexity guarantees?”

Hash map lookup/update is average O(1). Doubly linked list removal and insertion are O(1). So expected `get` and `put` are O(1), assuming map operations are average O(1). Memory is O(capacity), with both a value entry and a recency node per key.

### “What would you improve?”

Will validate positive capacity, prevent null values or use explicit presence checks, make dependency fields final, document synchronization assumptions, and demonstrate real eviction in `main`.

## 13. Code Improvements

### Fix the compile-breaking naming mismatch

Current source:

```java
class CacheLL {
    public Cache(...) { ... }
}
```

### Validate capacity and fields

```java
class InMemoryCacheStorage implements CacheStorage {
    private final Map<String, String> map = new HashMap<>();
    private final int capacity;

    public InMemoryCacheStorage(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.capacity = capacity;
    }

    @Override
    public boolean isFull() {
        return map.size() >= capacity;
    }
}
```

### Keep storage and strategy consistent

The coordinator assumes `evictKey()` returns a key that exists in storage. This should be documented as an interface contract. If the strategy and storage can be changed independently or fail, define a result and recovery policy rather than silently proceeding with an unknown key.

### Clarify the get contract for null

Current cache treats `null` as a cache miss. Either reject null keys/values, or add `containsKey` to storage so a stored null can be distinguished from absence. Also decide how a null key should behave; `HashMap` allows it, but the policy node map also allows it while sentinel keys are null, which makes debugging confusing even though sentinel nodes are not stored in `nodeMap`.

### Demonstrate eviction and recency

The current `main` inserts just one key, so it does not teach LRU behavior. A useful demo should fill capacity, access the oldest item, insert one more key, and inspect which value is missing. For example: put A, B, C; get A; put D; B should be evicted.

## 14. Key Learnings

- LRU removes the item least recently used, not necessarily the oldest inserted.
- Every successful access changes the order; an access can save an old item from eviction.
- A map gives quick key-to-node lookup; a doubly linked list gives quick recency updates and victim access.
- The list head is the eviction end and tail is the newest end in this implementation.
- Sentinels simplify edge cases; the dummy nodes are not cache entries.
- Separate storage from eviction policy so each can change independently.
- The state of two cooperating structures (value map and recency list) must remain consistent.
- Verify naming and signatures in real code: this file’s `CacheLL`/`Cache` mismatch means its intended behavior cannot run until fixed.
