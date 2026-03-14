package redis.service.cache;


public class RedisCacheService {

    private final RedisExpiryCache<String, String> cache = new RedisExpiryCache<>();

    private RedisCacheService() {
        // singleton
    }

    private static class RedisSetCommandServiceHelper {
        private static final RedisCacheService INSTANCE = new RedisCacheService();
    }

    public static RedisCacheService getInstance() {
        return RedisSetCommandServiceHelper.INSTANCE;
    }

    public synchronized boolean add(String key, String value, Long expiryTime) {
        return cache.add(key, value, expiryTime);
    }

    public String get(String key) {
        return cache.get(key);
    }
}
