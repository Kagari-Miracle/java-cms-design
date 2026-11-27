package com.example.cms.service;

import com.example.cms.common.PageResult;
import com.example.cms.dto.ArticleAuditDTO;
import com.example.cms.dto.ArticleFormDTO;
import com.example.cms.dto.ArticleQueryDTO;
import com.example.cms.dto.LoginUser;
import com.example.cms.vo.ArticleDetailVO;
import com.example.cms.vo.ArticleVO;

import java.util.List;

/**
 * 文章内容服务：草稿、提交审核、发布、下架、驳回的全流程。
 */
public interface ArticleService {

    /** 多条件分页查询。 */
    PageResult<ArticleVO> page(ArticleQueryDTO query);

    /** 文章详情（含正文）。 */
    ArticleDetailVO detail(Long id);

    /** 新增文章，初始状态为草稿。 */
    Long create(ArticleFormDTO dto, LoginUser current);

    /** 编辑文章，使用 version 做乐观锁；非管理员仅能编辑自己的文章。 */
    void update(ArticleFormDTO dto, LoginUser current);

    /** 提交审核：草稿 / 已下架 / 已驳回 -> 待审核。 */
    void submit(Long id, LoginUser current);

    /** 批量发布：待审核 -> 已发布。 */
    void batchPublish(List<Long> ids, LoginUser current);

    /** 批量下架：已发布 -> 已下架。 */
    void batchOffline(List<Long> ids, LoginUser current);

    /** 审核：待审核 -> 已发布 / 已驳回，驳回必须填写理由。 */
    void audit(Long id, ArticleAuditDTO dto, LoginUser current);

    /** 逻辑删除：已发布、待审核的文章先拒绝，需先下架 / 等待审核结束。 */
    void delete(Long id, LoginUser current);
}
