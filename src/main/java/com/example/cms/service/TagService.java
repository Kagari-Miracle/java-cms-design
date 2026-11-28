package com.example.cms.service;

import com.example.cms.common.PageResult;
import com.example.cms.dto.TagFormDTO;
import com.example.cms.dto.TagQueryDTO;
import com.example.cms.vo.ArticleVO;
import com.example.cms.vo.TagVO;

import java.util.List;

/**
 * 标签服务：增删改查、合并、按标签查文章。
 */
public interface TagService {

    /** 标签分页，带文章使用数。 */
    PageResult<TagVO> page(TagQueryDTO query);

    /** 启用中的标签列表，供下拉框使用。 */
    List<TagVO> options();

    /** 新增标签，返回主键。 */
    Long create(TagFormDTO dto);

    /** 编辑标签，使用 version 做乐观锁。 */
    void update(TagFormDTO dto);

    /** 删除标签，仍被文章使用时拒绝，提示先合并。 */
    void delete(Long id);

    /** 合并标签：把源标签的文章关联迁移到目标标签，再逻辑删除源标签。 */
    void merge(Long sourceId, Long targetId);

    /** 按标签分页查询文章。 */
    PageResult<ArticleVO> articlesByTag(Long tagId, long pageNum, long pageSize);
}
