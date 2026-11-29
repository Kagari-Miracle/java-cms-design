package com.example.cms.cache;

import com.example.cms.vo.CacheStatsVO;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * CMS 缓存门面。
 * <p>
 * 按业务域划分命名空间，不同域使用不同 TTL：
 * <ul>
 *     <li>categoryTree：分类树，300 秒，分类写操作主动失效；</li>
 *     <li>dashboard：看板概览 / 趋势 / 分布 / Top10，60 秒，内容写操作主动失效；</li>
 *     <li>menu：用户菜单树，180 秒，角色授权变更后失效。</li>
 * </ul>
 * 缓存本身不做持久化，容器重启后自动从数据库回源。
 */
@Component
public class CmsCacheManager {

    public static final String CATEGORY_TREE = "categoryTree";
    public static final String DASHBOARD = "dashboard";
    public static final String MENU = "menu";
    public static final String CONFIG = "config";

    private static final long CATEGORY_TREE_TTL_SECONDS = 300L;
    private static final long DASHBOARD_TTL_SECONDS = 60L;
    private static final long MENU_TTL_SECONDS = 180L;
    private static final long CONFIG_TTL_SECONDS = 300L;

    private final Map<String, LocalCache> caches = new LinkedHashMap<>();

    public CmsCacheManager() {
        caches.put(CATEGORY_TREE, new LocalCache());
        caches.put(DASHBOARD, new LocalCache());
        caches.put(MENU, new LocalCache());
        caches.put(CONFIG, new LocalCache());
    }

    /**
     * 通用读取：namespace 内以 key 为粒度缓存，未命中时回源。
     */
    public <T> T get(String namespace, String key, long ttlSeconds, Supplier<T> loader) {
        return cacheOf(namespace).get(key, ttlSeconds * 1000L, loader);
    }

    public <T> T getCategoryTree(String key, Supplier<T> loader) {
        return get(CATEGORY_TREE, key, CATEGORY_TREE_TTL_SECONDS, loader);
    }

    public <T> T getDashboard(String key, Supplier<T> loader) {
        return get(DASHBOARD, key, DASHBOARD_TTL_SECONDS, loader);
    }

    public <T> T getMenu(String key, Supplier<T> loader) {
        return get(MENU, key, MENU_TTL_SECONDS, loader);
    }

    public <T> T getConfig(String key, Supplier<T> loader) {
        return get(CONFIG, key, CONFIG_TTL_SECONDS, loader);
    }

    public void evictConfig() {
        cacheOf(CONFIG).clear();
    }

    public void evictCategoryTree() {
        cacheOf(CATEGORY_TREE).clear();
    }

    /** 看板各区块使用 section 前缀，统一清理即可保证写后读一致。 */
    public void evictDashboard() {
        cacheOf(DASHBOARD).clear();
    }

    /** 角色授权、权限菜单变化后清理所有用户的菜单缓存。 */
    public void evictMenu() {
        cacheOf(MENU).clear();
    }

    public void clearAll() {
        caches.values().forEach(LocalCache::clear);
    }

    /** 供缓存管理页面展示各命名空间指标。 */
    public List<CacheStatsVO> stats() {
        List<CacheStatsVO> list = new ArrayList<>();
        for (Map.Entry<String, LocalCache> item : caches.entrySet()) {
            LocalCache cache = item.getValue();
            CacheStatsVO vo = new CacheStatsVO();
            vo.setNamespace(item.getKey());
            vo.setSize(cache.size());
            vo.setHits(cache.getHits());
            vo.setMisses(cache.getMisses());
            vo.setLoads(cache.getLoads());
            vo.setEvictions(cache.getEvictions());
            vo.setHitRate(cache.hitRate());
            list.add(vo);
        }
        return list;
    }

    private LocalCache cacheOf(String namespace) {
        LocalCache cache = caches.get(namespace);
        if (cache == null) {
            throw new IllegalArgumentException("未定义的缓存命名空间：" + namespace);
        }
        return cache;
    }
}
