package com.example.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cms.dto.TagQueryDTO;
import com.example.cms.entity.SysTag;
import com.example.cms.vo.TagVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 标签持久层。文章数使用相关子查询统计，避免分组影响分页 count。
 */
@Mapper
public interface SysTagMapper extends BaseMapper<SysTag> {

    /** 标签分页，带文章使用数。 */
    IPage<TagVO> selectTagPage(Page<TagVO> page, @Param("query") TagQueryDTO query);

    /** 启用中的标签，供文章编辑页与列表筛选下拉使用。 */
    List<TagVO> selectTagOptions();

    /** 查询某篇文章已绑定的标签。 */
    List<TagVO> selectTagsByArticleId(@Param("articleId") Long articleId);

    /** 逻辑删除并改名，避免唯一索引挡住同名标签再次创建。 */
    int logicDeleteWithRename(@Param("id") Long id, @Param("name") String name);
}
