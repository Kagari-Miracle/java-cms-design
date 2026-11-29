package com.example.cms.cache;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalCacheTest {

    @Test
    void secondReadShouldHitCacheWithoutReloading() {
        LocalCache cache = new LocalCache();
        AtomicInteger loads = new AtomicInteger();

        String first = cache.get("k", 60_000L, () -> {
            loads.incrementAndGet();
            return "value";
        });
        String second = cache.get("k", 60_000L, () -> {
            loads.incrementAndGet();
            return "value";
        });

        assertEquals("value", first);
        assertEquals("value", second);
        assertEquals(1, loads.get());
        assertEquals(1L, cache.getHits());
        assertEquals(1L, cache.getMisses());
        assertEquals(50D, cache.hitRate());
    }

    @Test
    void expiredEntryShouldBeReloaded() throws InterruptedException {
        LocalCache cache = new LocalCache();
        cache.put("k", "old", 20L);
        Thread.sleep(60L);

        String value = cache.get("k", 60_000L, () -> "new");
        assertEquals("new", value);
        assertTrue(cache.getEvictions() >= 1L);
    }

    @Test
    void prefixInvalidationShouldOnlyRemoveMatchingKeys() {
        LocalCache cache = new LocalCache();
        cache.put("dashboard:overview", "a", 60_000L);
        cache.put("dashboard:trend", "b", 60_000L);
        cache.put("categoryTree:all", "c", 60_000L);

        cache.invalidatePrefix("dashboard:");

        assertEquals(1, cache.size());
        assertEquals("c", cache.getIfPresent("categoryTree:all"));
        assertNull(cache.getIfPresent("dashboard:overview"));
    }

    @Test
    void nullValueShouldNotBeCached() {
        LocalCache cache = new LocalCache();
        assertNull(cache.get("missing", 60_000L, () -> null));
        assertEquals(0, cache.size());
    }

    @Test
    void invalidArgumentsShouldBeRejected() {
        LocalCache cache = new LocalCache();
        assertThrows(IllegalArgumentException.class, () -> cache.get(null, 1000L, () -> "x"));
        assertThrows(IllegalArgumentException.class, () -> cache.get("k", 0L, () -> "x"));
        assertThrows(IllegalArgumentException.class, () -> cache.get("k", 1000L, null));
    }
}
