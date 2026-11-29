package com.example.cms.controller;

import com.example.cms.aspect.RequirePermission;
import com.example.cms.common.Result;
import com.example.cms.service.DashboardService;
import com.example.cms.vo.ArticleRankVO;
import com.example.cms.vo.CategoryDistributionVO;
import com.example.cms.vo.DashboardOverviewVO;
import com.example.cms.vo.DashboardVO;
import com.example.cms.vo.TrendPointVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 数据统计看板接口。
 * 概览卡片使用 dashboard:view（所有角色可见）；趋势、分布、排行属于统计图表，
 * 使用 stats:view 控制，前端根据权限决定是否渲染图表区域。
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/overview")
    @RequirePermission("dashboard:view")
    public Result<DashboardOverviewVO> overview() {
        return Result.success(dashboardService.overview());
    }

    @GetMapping("/trend")
    @RequirePermission("stats:view")
    public Result<List<TrendPointVO>> trend(@RequestParam(value = "days", defaultValue = "30") int days) {
        return Result.success(dashboardService.trend(days));
    }

    @GetMapping("/categories")
    @RequirePermission("stats:view")
    public Result<List<CategoryDistributionVO>> categories() {
        return Result.success(dashboardService.categoryDistribution());
    }

    @GetMapping("/top")
    @RequirePermission("stats:view")
    public Result<List<ArticleRankVO>> top(@RequestParam(value = "limit", defaultValue = "10") int limit) {
        return Result.success(dashboardService.topArticles(limit));
    }

    @GetMapping("/all")
    @RequirePermission("stats:view")
    public Result<DashboardVO> all(@RequestParam(value = "days", defaultValue = "30") int days,
                                   @RequestParam(value = "limit", defaultValue = "10") int limit) {
        return Result.success(dashboardService.all(days, limit));
    }
}
