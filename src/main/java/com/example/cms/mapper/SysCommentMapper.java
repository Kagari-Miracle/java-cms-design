package com.example.cms.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cms.dto.CommentQueryDTO;
import com.example.cms.entity.SysComment;
import com.example.cms.vo.CommentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 评论持久层。审核与删除都带状态条件，保证并发下状态不被重复流转。
 */
@Mapper
public interface SysCommentMapper extends BaseMapper<SysComment> {

    /** 评论分页，联表带出文章标题、评论人 / 审核人昵称与父评论内容。 */
    IPage<CommentVO> selectCommentPage(Page<CommentVO> page, @Param("query") CommentQueryDTO query);

    /** 审核：只有待审核评论能被流转，返回影响行数用于并发判断。 */
    int audit(@Param("id") Long id,
              @Param("status") Integer status,
              @Param("auditUserId") Long auditUserId,
              @Param("auditRemark") String auditRemark);

    /** 逻辑删除评论。 */
    int logicDelete(@Param("id") Long id);

    /** 统计某条评论下未删除的回复数。 */
    long countReplies(@Param("id") Long id);

    /** 同步文章冗余评论数，delta 可为负数，最低保持 0。 */
    int updateArticleCommentCount(@Param("articleId") Long articleId, @Param("delta") int delta);
}
