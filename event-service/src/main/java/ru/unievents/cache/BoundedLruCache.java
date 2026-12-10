package ru.unievents.cache;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

public class BoundedLruCache<K, V> {
    private record CacheEntry<V>(V value, long expiresAtMillis) {
        boolean isExpired(long nowMillis) {
            return nowMillis >= expiresAtMillis;
        }
    }

    private final int maxCapacity;
    private final long defaultTtlMillis;
    private final Map<K, CacheEntry<V>> map;
    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();
    private final AtomicLong evictions = new AtomicLong();

    public BoundedLruCache(int maxCapacity, long defaultTtlMillis) {
        if (maxCapacity <= 0) {
            throw new IllegalArgumentException("maxCapacity must be positive");
        }
        if (defaultTtlMillis <= 0) {
            throw new IllegalArgumentException("defaultTtlMillis must be positive");
        }
        this.maxCapacity = maxCapacity;
        this.defaultTtlMillis = defaultTtlMillis;
        this.map = new LinkedHashMap<>(Math.min(maxCapacity, 64), 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, CacheEntry<V>> eldest) {
                if (size() > BoundedLruCache.this.maxCapacity) {
                    evictions.incrementAndGet();
                    return true;
                }
                return false;
            }
        };
    }

    public synchronized Optional<V> get(K key) {
        CacheEntry<V> entry = map.get(key);
        if (entry == null) {
            misses.incrementAndGet();
            return Optional.empty();
        }
        if (entry.isExpired(System.currentTimeMillis())) {
            map.remove(key);
            evictions.incrementAndGet();
            misses.incrementAndGet();
            return Optional.empty();
        }
        hits.incrementAndGet();
        return Optional.of(entry.value());
    }

    public void put(K key, V value) {
        put(key, value, defaultTtlMillis);
    }

    public synchronized void put(K key, V value, long ttlMillis) {
        long expiresAt = System.currentTimeMillis() + Math.max(1L, ttlMillis);
        map.put(key, new CacheEntry<>(value, expiresAt));
    }

    public synchronized void evict(K key) {
        map.remove(key);
    }

    public synchronized void clear() {
        map.clear();
    }

    public synchronized int size() {
        return map.size();
    }

    public int getMaxCapacity() {
        return maxCapacity;
    }

    public long getHits() {
        return hits.get();
    }

    public long getMisses() {
        return misses.get();
    }

    public long getEvictions() {
        return evictions.get();
    }
}
