package redis.dto;

public record RedisEntry<K>(K key, long expiryTime) implements Comparable<RedisEntry<K>> {

    @Override
    public int compareTo(RedisEntry<K> o) {
        return Long.compare(this.expiryTime, o.expiryTime);
    }
}
