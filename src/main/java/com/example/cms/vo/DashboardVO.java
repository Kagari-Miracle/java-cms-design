package com.example.cms.vo;

import java.util.Collections;
import java.util.List;

/**
 * 看板聚合结果，一次请求返回全部区块，减少首屏请求数。
 */
public class DashboardVO {

    private DashboardOverviewVO overview;
    private List<TrendPointVO> trend = Collections.emptyList();
    private List<CategoryDistributionVO> categories = Collections.emptyList();
    private List<ArticleRankVO> topArticles = Collections.emptyList();
    private String generatedAt;

    public DashboardOverviewVO getOverview() {
        return overview;
    }

    public void setOverview(DashboardOverviewVO overview) {
        this.overview = overview;
    }

    public List<TrendPointVO> getTrend() {
        return trend;
    }

    public void setTrend(List<TrendPointVO> trend) {
        this.trend = trend == null ? Collections.emptyList() : trend;
    }

    public List<CategoryDistributionVO> getCategories() {
        return categories;
    }

    public void setCategories(List<CategoryDistributionVO> categories) {
        this.categories = categories == null ? Collections.emptyList() : categories;
    }

    public List<ArticleRankVO> getTopArticles() {
        return topArticles;
    }

    public void setTopArticles(List<ArticleRankVO> topArticles) {
        this.topArticles = topArticles == null ? Collections.emptyList() : topArticles;
    }

    public String getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(String generatedAt) {
        this.generatedAt = generatedAt;
    }
}
