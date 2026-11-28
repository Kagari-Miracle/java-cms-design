package com.example.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.cms.entity.SysArticleTag;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 文章-标签关联持久层。联合主键不适合按单主键 CRUD，统一走显式 SQL。
 */
@Mapper
public interface SysArticleTagMapper extends BaseMapper<SysArticleTag> {

    /** 文章重新打标前清空旧关联。 */
    int deleteByArticleId(@Param("articleId") Long articleId);

    /** 批量建立文章与标签的绑定，重复绑定由 INSERT IGNORE 自动跳过。 */
    int insertBatch(@Param("articleId") Long articleId, @Param("tagIds") List<Long> tagIds);

    /** 删除某标签的全部关联，标签合并时使用。 */
    int deleteByTagId(@Param("tagId") Long tagId);

    /** 把源标签的关联迁移到目标标签，已存在的关系跳过。 */
    int migrateTag(@Param("sourceId") Long sourceId, @Param("targetId") Long targetId);

    /** 统计仍在使用该标签的未删除文章数。 */
    long countByTagId(@Param("tagId") Long tagId);

    /** 查询文章已绑定的标签 ID，供编辑页回填。 */
    List<Long> selectTagIdsByArticleId(@Param("articleId") Long articleId);
}
