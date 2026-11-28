package com.example.cms.service;

import com.example.cms.common.PageResult;
import com.example.cms.dto.CommentAuditDTO;
import com.example.cms.dto.CommentFormDTO;
import com.example.cms.dto.CommentQueryDTO;
import com.example.cms.dto.LoginUser;
import com.example.cms.vo.CommentVO;

/**
 * 评论服务：发表、回复、分页查询、审核与删除。
 */
public interface CommentService {

    /** 评论分页，支持按文章、状态与关键字筛选。 */
    PageResult<CommentVO> page(CommentQueryDTO query);

    /** 发表评论或回复，返回主键；新评论默认待审核。 */
    Long create(CommentFormDTO dto, LoginUser current, String ip);

    /** 审核评论：通过 / 拒绝，拒绝必须填写原因。 */
    void audit(Long id, CommentAuditDTO dto, LoginUser current);

    /** 逻辑删除评论，存在回复时拒绝。 */
    void delete(Long id, LoginUser current);
}
