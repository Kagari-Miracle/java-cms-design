package com.example.cms.service;

import com.example.cms.cache.CmsCacheManager;
import com.example.cms.common.BusinessException;
import com.example.cms.mapper.DashboardMapper;
import com.example.cms.service.impl.DashboardServiceImpl;
import com.example.cms.vo.ArticleRankVO;
import com.example.cms.vo.CategoryDistributionVO;
import com.example.cms.vo.DashboardOverviewVO;
import com.example.cms.vo.DashboardVO;
import com.example.cms.vo.TrendPointVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DashboardServiceImplTest {

    private DashboardMapper mapper;
    private DashboardServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = Mockito.mock(DashboardMapper.class);
        service = new DashboardServiceImpl(mapper, new CmsCacheManager());
    }

    @Test
    void trendShouldFillMissingDaysAndMergeMetrics() {
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        TrendPointVO published = new TrendPointVO();
        published.setDate(today);
        published.setPublished(3);
        TrendPointVO created = new TrendPointVO();
        created.setDate(today);
        created.setCreated(5);
        TrendPointVO comments = new TrendPointVO();
        comments.setDate(today);
        comments.setComments(7);

        when(mapper.selectCreatedTrend(any(), any())).thenReturn(List.of(created));
        when(mapper.selectPublishedTrend(any(), any())).thenReturn(List.of(published));
        when(mapper.selectCommentTrend(any(), any())).thenReturn(List.of(comments));

        List<TrendPointVO> trend = service.trend(30);
        assertEquals(30, trend.size());
        TrendPointVO last = trend.get(29);
        assertEquals(today, last.getDate());
        assertEquals(5, last.getCreated());
        assertEquals(3, last.getPublished());
        assertEquals(7, last.getComments());
        assertEquals(0, trend.get(0).getCreated());
    }

    @Test
    void overviewAndDistributionShouldBeCached() {
        DashboardOverviewVO overview = new DashboardOverviewVO();
        overview.setTotalArticles(10);
        when(mapper.selectOverview()).thenReturn(overview);

        CategoryDistributionVO big = category(1L, "技术", 8);
        CategoryDistributionVO small = category(2L, "生活", 2);
        when(mapper.selectCategoryDistribution()).thenReturn(List.of(big, small));

        assertEquals(10, service.overview().getTotalArticles());
        assertEquals(10, service.overview().getTotalArticles());
        verify(mapper, times(1)).selectOverview();

        List<CategoryDistributionVO> distribution = service.categoryDistribution();
        assertEquals(80D, distribution.get(0).getPercent());
        assertEquals(20D, distribution.get(1).getPercent());
        service.categoryDistribution();
        verify(mapper, times(1)).selectCategoryDistribution();
    }

    @Test
    void distributionShouldMergeExtraCategoriesIntoOther() {
        List<CategoryDistributionVO> rows = new java.util.ArrayList<>();
        // 与服务层约定一致：Mapper 已按文章数倒序返回
        for (int i = 14; i >= 1; i--) {
            rows.add(category((long) i, "分类" + i, i));
        }
        when(mapper.selectCategoryDistribution()).thenReturn(rows);

        List<CategoryDistributionVO> result = service.categoryDistribution();
        assertEquals(12, result.size());
        CategoryDistributionVO other = result.get(11);
        assertEquals("其他分类", other.getCategoryName());
        assertEquals(6, other.getArticleCount());
    }

    @Test
    void topArticlesShouldRespectLimitValidation() {
        ArticleRankVO rank = new ArticleRankVO();
        rank.setId(1L);
        rank.setTitle("热门文章");
        when(mapper.selectTopArticles(anyInt())).thenReturn(List.of(rank));

        assertEquals(1, service.topArticles(10).size());
        assertThrows(BusinessException.class, () -> service.topArticles(50));
        assertThrows(BusinessException.class, () -> service.trend(1));
        assertThrows(BusinessException.class, () -> service.trend(120));
    }

    @Test
    void allShouldComposeEverySection() {
        when(mapper.selectOverview()).thenReturn(new DashboardOverviewVO());
        when(mapper.selectCreatedTrend(any(), any())).thenReturn(Collections.emptyList());
        when(mapper.selectPublishedTrend(any(), any())).thenReturn(Collections.emptyList());
        when(mapper.selectCommentTrend(any(), any())).thenReturn(Collections.emptyList());
        when(mapper.selectCategoryDistribution()).thenReturn(Collections.emptyList());
        when(mapper.selectTopArticles(anyInt())).thenReturn(Collections.emptyList());

        DashboardVO dashboard = service.all(7, 5);
        assertNotNull(dashboard.getOverview());
        assertEquals(7, dashboard.getTrend().size());
        assertNotNull(dashboard.getGeneratedAt());
    }

    private CategoryDistributionVO category(Long id, String name, long count) {
        CategoryDistributionVO vo = new CategoryDistributionVO();
        vo.setCategoryId(id);
        vo.setCategoryName(name);
        vo.setArticleCount(count);
        return vo;
    }
}
