package com.example.cms.service;

import com.example.cms.vo.ArticleRankVO;
import com.example.cms.vo.CategoryDistributionVO;
import com.example.cms.vo.DashboardOverviewVO;
import com.example.cms.vo.DashboardVO;
import com.example.cms.vo.TrendPointVO;

import java.util.List;

/**
 * 数据统计看板服务。各区块独立缓存，可单独刷新。
 */
public interface DashboardService {

    DashboardOverviewVO overview();

    List<TrendPointVO> trend(int days);

    List<CategoryDistributionVO> categoryDistribution();

    List<ArticleRankVO> topArticles(int limit);

    /** 首屏聚合：概览 + 趋势 + 分类分布 + Top10。 */
    DashboardVO all(int days, int limit);
}
