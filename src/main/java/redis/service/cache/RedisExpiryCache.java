package redis.service.cache;

import redis.dto.RedisEntry;

import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;

public class RedisExpiryCache<K, V> {

    private final Map<K, V> cache;
    private final PriorityQueue<RedisEntry<K>> expiryQueue;

    public RedisExpiryCache() {
        this.cache = new HashMap<>();
        this.expiryQueue = new PriorityQueue<>();
    }

    public synchronized boolean add(K key, V value, Long expiryTime) {
        long currentTime = System.currentTimeMillis();
        String log;

        if (expiryTime == null) {
            cache.put(key, value);

            log = String.format("Added key: %s, value: %s w/o expiry time", key, value);
            System.out.println(log);

            return true;
        }

        if (expiryTime <= currentTime) {
            return false;
        }

        cache.put(key, value);

        log = String.format("Added key: %s, value: %s w expiry time: %s", key, value, expiryTime);
        System.out.println(log);

        return expiryQueue.add(new RedisEntry<>(key, expiryTime));
    }

    public V get(K key) {
        removeExpiredKeys();
        return cache.get(key);
    }

    private void removeExpiredKeys() {
        long currentTime = System.currentTimeMillis();

        while (!expiryQueue.isEmpty() && expiryQueue.peek().expiryTime() <= currentTime) {
            RedisEntry<K> entry = expiryQueue.poll();
            K keyToRemove = entry.key();

            cache.remove(keyToRemove);

            System.out.println("Removed expired key: " + keyToRemove);
        }
    }
}
