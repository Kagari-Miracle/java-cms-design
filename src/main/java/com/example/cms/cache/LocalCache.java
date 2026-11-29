package com.example.cms.cache;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * 基于 ConcurrentHashMap 的本地 TTL 缓存。
 * <p>
 * 课程要求不引入 Redis，这里实现最常用的三种能力：
 * 1. 读取时按过期时间惰性淘汰，避免后台线程；
 * 2. 通过 Supplier 完成“缓存未命中再回源”，回源结果自动写入；
 * 3. 提供命中率、加载次数、淘汰次数等运行指标，便于看板与答辩演示。
 * <p>
 * value 不允许为 null：空结果通常代表“数据不存在”，缓存后反而会掩盖新增数据。
 */
public class LocalCache {

    /** 缓存条目：值与绝对过期时间（毫秒时间戳）。 */
    private static final class Entry {
        private final Object value;
        private final long expireAt;

        private Entry(Object value, long expireAt) {
            this.value = value;
            this.expireAt = expireAt;
        }
    }

    private final ConcurrentHashMap<String, Entry> store = new ConcurrentHashMap<>();
    private final AtomicLong hits = new AtomicLong();
    private final AtomicLong misses = new AtomicLong();
    private final AtomicLong loads = new AtomicLong();
    private final AtomicLong evictions = new AtomicLong();

    /**
     * 读取缓存；未命中或已过期时调用 loader 回源并写入。
     *
     * @param key       缓存键
     * @param ttlMillis 存活时间，必须大于 0
     * @param loader    回源逻辑
     */
    @SuppressWarnings("unchecked")
    public <T> T get(String key, long ttlMillis, Supplier<T> loader) {
        if (key == null || loader == null) {
            throw new IllegalArgumentException("缓存键与回源逻辑不能为空");
        }
        if (ttlMillis <= 0) {
            throw new IllegalArgumentException("缓存存活时间必须大于 0");
        }
        long now = System.currentTimeMillis();
        Entry entry = store.get(key);
        if (entry != null) {
            if (entry.expireAt > now) {
                hits.incrementAndGet();
                return (T) entry.value;
            }
            // 过期条目立即移除，避免内存泄漏
            if (store.remove(key, entry)) {
                evictions.incrementAndGet();
            }
        }
        misses.incrementAndGet();
        T value = loader.get();
        loads.incrementAndGet();
        if (value != null) {
            store.put(key, new Entry(value, now + ttlMillis));
        }
        return value;
    }

    /** 仅读取，不触发回源。过期条目同样会被清理。 */
    @SuppressWarnings("unchecked")
    public <T> T getIfPresent(String key) {
        Entry entry = key == null ? null : store.get(key);
        if (entry == null) {
            return null;
        }
        if (entry.expireAt <= System.currentTimeMillis()) {
            if (store.remove(key, entry)) {
                evictions.incrementAndGet();
            }
            return null;
        }
        hits.incrementAndGet();
        return (T) entry.value;
    }

    public void put(String key, Object value, long ttlMillis) {
        if (key == null || value == null) {
            return;
        }
        if (ttlMillis <= 0) {
            throw new IllegalArgumentException("缓存存活时间必须大于 0");
        }
        store.put(key, new Entry(value, System.currentTimeMillis() + ttlMillis));
    }

    public void invalidate(String key) {
        if (key != null && store.remove(key) != null) {
            evictions.incrementAndGet();
        }
    }

    /** 按前缀失效，例如看板的 overview / trend / top 统一清理。 */
    public void invalidatePrefix(String prefix) {
        if (prefix == null) {
            clear();
            return;
        }
        for (Map.Entry<String, Entry> item : store.entrySet()) {
            if (item.getKey().startsWith(prefix) && store.remove(item.getKey(), item.getValue())) {
                evictions.incrementAndGet();
            }
        }
    }

    public void clear() {
        int size = store.size();
        store.clear();
        if (size > 0) {
            evictions.addAndGet(size);
        }
    }

    public int size() {
        return store.size();
    }

    public long getHits() {
        return hits.get();
    }

    public long getMisses() {
        return misses.get();
    }

    public long getLoads() {
        return loads.get();
    }

    public long getEvictions() {
        return evictions.get();
    }

    /** 命中率 = 命中次数 /（命中 + 未命中），无访问时返回 0。 */
    public double hitRate() {
        long total = hits.get() + misses.get();
        if (total == 0) {
            return 0D;
        }
        return Math.round(hits.get() * 10000D / total) / 100D;
    }
}
