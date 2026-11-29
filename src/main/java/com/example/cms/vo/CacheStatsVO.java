package com.example.cms.vo;

/**
 * 缓存运行指标。命中率单位为百分比，保留两位小数。
 */
public class CacheStatsVO {

    private String namespace;
    private int size;
    private long hits;
    private long misses;
    private long loads;
    private long evictions;
    private double hitRate;

    public String getNamespace() {
        return namespace;
    }

    public void setNamespace(String namespace) {
        this.namespace = namespace;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public long getHits() {
        return hits;
    }

    public void setHits(long hits) {
        this.hits = hits;
    }

    public long getMisses() {
        return misses;
    }

    public void setMisses(long misses) {
        this.misses = misses;
    }

    public long getLoads() {
        return loads;
    }

    public void setLoads(long loads) {
        this.loads = loads;
    }

    public long getEvictions() {
        return evictions;
    }

    public void setEvictions(long evictions) {
        this.evictions = evictions;
    }

    public double getHitRate() {
        return hitRate;
    }

    public void setHitRate(double hitRate) {
        this.hitRate = hitRate;
    }
}
