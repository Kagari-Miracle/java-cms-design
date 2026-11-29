package com.example.cms.service.impl;

import com.example.cms.cache.CmsCacheManager;
import com.example.cms.common.BusinessException;
import com.example.cms.common.ResultCode;
import com.example.cms.mapper.DashboardMapper;
import com.example.cms.service.DashboardService;
import com.example.cms.vo.ArticleRankVO;
import com.example.cms.vo.CategoryDistributionVO;
import com.example.cms.vo.DashboardOverviewVO;
import com.example.cms.vo.DashboardVO;
import com.example.cms.vo.TrendPointVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 看板实现。聚合查询结果缓存 60 秒，文章 / 评论写操作会主动清理。
 */
@Service
public class DashboardServiceImpl implements DashboardService {

    private static final int DEFAULT_DAYS = 30;
    private static final int MIN_DAYS = 7;
    private static final int MAX_DAYS = 90;
    private static final int DEFAULT_TOP = 10;
    private static final int MAX_TOP = 20;
    private static final int MAX_CATEGORY_SLICES = 12;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final DashboardMapper dashboardMapper;
    private final CmsCacheManager cacheManager;

    public DashboardServiceImpl(DashboardMapper dashboardMapper, CmsCacheManager cacheManager) {
        this.dashboardMapper = dashboardMapper;
        this.cacheManager = cacheManager;
    }

    @Override
    public DashboardOverviewVO overview() {
        return cacheManager.getDashboard("overview", dashboardMapper::selectOverview);
    }

    @Override
    public List<TrendPointVO> trend(int days) {
        int actualDays = normalizeDays(days);
        return cacheManager.getDashboard("trend:" + actualDays, () -> loadTrend(actualDays));
    }

    /**
     * 三张表分别按天分组，再合并到连续日期轴上。
     * 数据库只返回有数据的日期，缺失日期在这里补 0，前端无需再做空洞处理。
     */
    private List<TrendPointVO> loadTrend(int days) {
        LocalDate today = LocalDate.now();
        LocalDate firstDay = today.minusDays(days - 1L);
        LocalDateTime start = firstDay.atStartOfDay();
        LocalDateTime end = LocalDate.now().plusDays(1).atStartOfDay();

        Map<String, TrendPointVO> points = new LinkedHashMap<>();
        for (int i = 0; i < days; i++) {
            String date = firstDay.plusDays(i).format(DATE_FORMATTER);
            TrendPointVO point = new TrendPointVO();
            point.setDate(date);
            points.put(date, point);
        }
        merge(points, dashboardMapper.selectCreatedTrend(start, end), Metric.CREATED);
        merge(points, dashboardMapper.selectPublishedTrend(start, end), Metric.PUBLISHED);
        merge(points, dashboardMapper.selectCommentTrend(start, end), Metric.COMMENTS);
        return new ArrayList<>(points.values());
    }

    private void merge(Map<String, TrendPointVO> points, List<TrendPointVO> source, Metric metric) {
        if (source == null || source.isEmpty()) {
            return;
        }
        for (TrendPointVO row : source) {
            if (row == null || row.getDate() == null) {
                continue;
            }
            TrendPointVO target = points.get(row.getDate());
            if (target == null) {
                // 理论上不会发生；防御数据库时区与 JVM 时区不一致产生的越界日期
                continue;
            }
            if (metric == Metric.CREATED) {
                target.setCreated(row.getCreated());
            } else if (metric == Metric.PUBLISHED) {
                target.setPublished(row.getPublished());
            } else {
                target.setComments(row.getComments());
            }
        }
    }

    @Override
    public List<CategoryDistributionVO> categoryDistribution() {
        return cacheManager.getDashboard("categories", () -> {
            List<CategoryDistributionVO> rows = dashboardMapper.selectCategoryDistribution();
            if (rows == null || rows.isEmpty()) {
                return new ArrayList<>();
            }
            long total = rows.stream().mapToLong(CategoryDistributionVO::getArticleCount).sum();
            for (CategoryDistributionVO row : rows) {
                row.setPercent(percent(row.getArticleCount(), total));
            }
            if (rows.size() > MAX_CATEGORY_SLICES) {
                // 超出 12 个分类时合并为“其他”，避免柱状图过长
                List<CategoryDistributionVO> kept = new ArrayList<>(rows.subList(0, MAX_CATEGORY_SLICES - 1));
                long otherCount = 0L;
                for (CategoryDistributionVO row : rows.subList(MAX_CATEGORY_SLICES - 1, rows.size())) {
                    otherCount += row.getArticleCount();
                }
                CategoryDistributionVO other = new CategoryDistributionVO();
                other.setCategoryId(null);
                other.setCategoryName("其他分类");
                other.setArticleCount(otherCount);
                other.setPercent(percent(otherCount, total));
                kept.add(other);
                return kept;
            }
            return rows;
        });
    }

    @Override
    public List<ArticleRankVO> topArticles(int limit) {
        int actualLimit = normalizeTop(limit);
        return cacheManager.getDashboard("top:" + actualLimit,
                () -> dashboardMapper.selectTopArticles(actualLimit));
    }

    @Override
    public DashboardVO all(int days, int limit) {
        DashboardVO dashboard = new DashboardVO();
        dashboard.setOverview(overview());
        dashboard.setTrend(trend(days));
        dashboard.setCategories(categoryDistribution());
        dashboard.setTopArticles(topArticles(limit));
        dashboard.setGeneratedAt(LocalDateTime.now().format(DATE_TIME_FORMATTER));
        return dashboard;
    }

    private int normalizeDays(int days) {
        if (days <= 0) {
            return DEFAULT_DAYS;
        }
        if (days < MIN_DAYS || days > MAX_DAYS) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "趋势天数必须在 " + MIN_DAYS + " 到 " + MAX_DAYS + " 之间");
        }
        return days;
    }

    private int normalizeTop(int limit) {
        if (limit <= 0) {
            return DEFAULT_TOP;
        }
        if (limit > MAX_TOP) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "Top 数量不能超过 " + MAX_TOP);
        }
        return limit;
    }

    private double percent(long count, long total) {
        if (total <= 0) {
            return 0D;
        }
        return BigDecimal.valueOf(count * 100D / total)
                .setScale(2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    /** 趋势指标类型，用于把三张查询结果写入同一行。 */
    private enum Metric {
        CREATED, PUBLISHED, COMMENTS
    }
}
