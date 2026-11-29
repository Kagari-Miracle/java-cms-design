package com.example.cms.mapper;

import com.example.cms.vo.ArticleRankVO;
import com.example.cms.vo.CategoryDistributionVO;
import com.example.cms.vo.DashboardOverviewVO;
import com.example.cms.vo.TrendPointVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 看板聚合查询。只读统计，不经过 MyBatis-Plus 条件构造器，
 * 统一在 XML 中手写 SQL 便于做分组与索引优化说明。
 */
@Mapper
public interface DashboardMapper {

    /** 概览：文章各状态、评论、用户、分类、标签、附件与今日新增。 */
    DashboardOverviewVO selectOverview();

    List<TrendPointVO> selectCreatedTrend(@Param("start") LocalDateTime start,
                                          @Param("end") LocalDateTime end);

    List<TrendPointVO> selectPublishedTrend(@Param("start") LocalDateTime start,
                                            @Param("end") LocalDateTime end);

    List<TrendPointVO> selectCommentTrend(@Param("start") LocalDateTime start,
                                          @Param("end") LocalDateTime end);

    /** 分类文章分布，按文章数倒序；服务层负责计算百分比与截断。 */
    List<CategoryDistributionVO> selectCategoryDistribution();

    /** 已发布文章浏览量 Top N。 */
    List<ArticleRankVO> selectTopArticles(@Param("limit") int limit);
}
