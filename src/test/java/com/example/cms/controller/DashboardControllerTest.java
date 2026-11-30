package com.example.cms.controller;

import com.example.cms.common.GlobalExceptionHandler;
import com.example.cms.service.DashboardService;
import com.example.cms.vo.ArticleRankVO;
import com.example.cms.vo.CategoryDistributionVO;
import com.example.cms.vo.DashboardOverviewVO;
import com.example.cms.vo.DashboardVO;
import com.example.cms.vo.TrendPointVO;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Arrays;
import java.util.Collections;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 数据看板接口集成测试：概览、趋势默认参数、分类分布、排行与聚合响应。
 */
class DashboardControllerTest {

    private DashboardService dashboardService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        dashboardService = Mockito.mock(DashboardService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new DashboardController(dashboardService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void overviewShouldReturnCounters() throws Exception {
        DashboardOverviewVO overview = new DashboardOverviewVO();
        overview.setTotalArticles(128);
        overview.setPublishedArticles(96);
        overview.setPendingArticles(7);
        overview.setTotalComments(340);
        when(dashboardService.overview()).thenReturn(overview);

        mockMvc.perform(get("/api/dashboard/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.totalArticles").value(128))
                .andExpect(jsonPath("$.data.publishedArticles").value(96))
                .andExpect(jsonPath("$.data.pendingArticles").value(7))
                .andExpect(jsonPath("$.data.totalComments").value(340));
    }

    @Test
    void trendShouldUseDefaultDays() throws Exception {
        TrendPointVO point = new TrendPointVO();
        point.setDate("2026-11-29");
        point.setCreated(5);
        point.setPublished(3);
        when(dashboardService.trend(30)).thenReturn(Collections.singletonList(point));

        mockMvc.perform(get("/api/dashboard/trend"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].date").value("2026-11-29"))
                .andExpect(jsonPath("$.data[0].created").value(5))
                .andExpect(jsonPath("$.data[0].published").value(3));
        verify(dashboardService).trend(30);
    }

    @Test
    void trendShouldPassCustomDays() throws Exception {
        when(dashboardService.trend(7)).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/dashboard/trend").param("days", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
        verify(dashboardService).trend(7);
    }

    @Test
    void categoriesShouldReturnDistribution() throws Exception {
        CategoryDistributionVO item = new CategoryDistributionVO();
        item.setCategoryId(1L);
        item.setCategoryName("后端开发");
        item.setArticleCount(18L);
        when(dashboardService.categoryDistribution()).thenReturn(Arrays.asList(item));

        mockMvc.perform(get("/api/dashboard/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].categoryName").value("后端开发"))
                .andExpect(jsonPath("$.data[0].articleCount").value(18));
    }

    @Test
    void topShouldUseDefaultLimit() throws Exception {
        ArticleRankVO rank = new ArticleRankVO();
        rank.setId(2L);
        rank.setTitle("浏览量最高的文章");
        rank.setViewCount(520);
        when(dashboardService.topArticles(10)).thenReturn(Collections.singletonList(rank));

        mockMvc.perform(get("/api/dashboard/top"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("浏览量最高的文章"))
                .andExpect(jsonPath("$.data[0].viewCount").value(520));
        verify(dashboardService).topArticles(10);
    }

    @Test
    void allShouldAggregateSections() throws Exception {
        DashboardOverviewVO overview = new DashboardOverviewVO();
        overview.setTotalUsers(12);
        DashboardVO dashboard = new DashboardVO();
        dashboard.setOverview(overview);
        dashboard.setTrend(Collections.emptyList());
        dashboard.setCategories(Collections.emptyList());
        dashboard.setTopArticles(Collections.emptyList());
        dashboard.setGeneratedAt("2026-11-30 10:00:00");
        when(dashboardService.all(30, 10)).thenReturn(dashboard);

        mockMvc.perform(get("/api/dashboard/all"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.overview.totalUsers").value(12))
                .andExpect(jsonPath("$.data.generatedAt").value("2026-11-30 10:00:00"));
    }
}
