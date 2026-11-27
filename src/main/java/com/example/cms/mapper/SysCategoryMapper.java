package com.example.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.cms.dto.CategoryArticleCount;
import com.example.cms.entity.SysCategory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 分类持久层。树形组装在服务层完成，这里只提供统计与显式版本号更新。
 */
@Mapper
public interface SysCategoryMapper extends BaseMapper<SysCategory> {

    /** 按分类统计未删除文章数，一次查询避免逐节点 count。 */
    List<CategoryArticleCount> selectArticleCounts();

    /** 统计某分类下未删除文章数，删除前引用校验使用。 */
    long countArticles(@Param("categoryId") Long categoryId);

    /** 排序更新，版本号自增，保证并发排序后编辑能感知变更。 */
    int updateSort(@Param("id") Long id, @Param("sort") Integer sort);

    /** 启停更新，版本号自增。 */
    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    /** 逻辑删除并重命名，释放同层唯一索引占用的名称。 */
    int logicDeleteWithRename(@Param("id") Long id, @Param("name") String name);
}
