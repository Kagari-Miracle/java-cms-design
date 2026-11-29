package com.example.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cms.dto.ArticleQueryDTO;
import com.example.cms.entity.SysArticle;
import com.example.cms.vo.ArticleDetailVO;
import com.example.cms.vo.ArticleVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章持久层。列表与详情走多表关联查询，状态流转走带条件的更新语句。
 */
@Mapper
public interface SysArticleMapper extends BaseMapper<SysArticle> {

    /** 多条件分页查询，categoryIds 为已展开的分类范围（含子分类时由服务层计算）。 */
    IPage<ArticleVO> selectArticlePage(Page<ArticleVO> page,
                                       @Param("query") ArticleQueryDTO query,
                                       @Param("categoryIds") List<Long> categoryIds,
                                       @Param("beginTime") LocalDateTime beginTime,
                                       @Param("endTime") LocalDateTime endTime);

    /** 导出查询：与列表同条件、同排序，但不受分页插件限制，由服务层限制最大条数。 */
    List<ArticleVO> selectArticleExportList(@Param("query") ArticleQueryDTO query,
                                            @Param("categoryIds") List<Long> categoryIds,
                                            @Param("beginTime") LocalDateTime beginTime,
                                            @Param("endTime") LocalDateTime endTime);

    /** 详情查询，带分类名、作者昵称、审核人昵称与正文。 */
    ArticleDetailVO selectDetailById(@Param("id") Long id);

    /** 提交审核：草稿 / 已驳回 -> 待审核，同时清空上一次的审核意见。 */
    int submitForAudit(@Param("id") Long id);

    /** 审核：待审核 -> 已发布 / 已驳回，带版本号条件。 */
    int auditWithVersion(@Param("id") Long id,
                         @Param("version") Integer version,
                         @Param("status") Integer status,
                         @Param("auditUserId") Long auditUserId,
                         @Param("auditRemark") String auditRemark,
                         @Param("publishTime") LocalDateTime publishTime);

    /** 批量发布：待审核 -> 已发布。 */
    int batchPublish(@Param("ids") List<Long> ids,
                     @Param("auditUserId") Long auditUserId,
                     @Param("auditRemark") String auditRemark);

    /** 批量下架：已发布 -> 已下架。 */
    int batchOffline(@Param("ids") List<Long> ids);

    /** 逻辑删除，返回受影响行数用于并发判断。 */
    int logicDelete(@Param("id") Long id);
}
