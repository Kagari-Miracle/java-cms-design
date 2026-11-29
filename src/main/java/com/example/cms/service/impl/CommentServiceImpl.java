package com.example.cms.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cms.cache.CmsCacheManager;
import com.example.cms.common.BusinessException;
import com.example.cms.common.CommentStatus;
import com.example.cms.common.PageResult;
import com.example.cms.common.ResultCode;
import com.example.cms.common.UnauthorizedException;
import com.example.cms.dto.CommentAuditDTO;
import com.example.cms.dto.CommentFormDTO;
import com.example.cms.dto.CommentQueryDTO;
import com.example.cms.dto.LoginUser;
import com.example.cms.entity.SysArticle;
import com.example.cms.entity.SysComment;
import com.example.cms.mapper.SysArticleMapper;
import com.example.cms.mapper.SysCommentMapper;
import com.example.cms.service.CommentService;
import com.example.cms.service.SystemConfigService;
import com.example.cms.vo.CommentVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 评论服务实现。
 * 状态流转：待审核(0) -> 通过(1) / 拒绝(2)；只有通过的评论计入文章冗余评论数。
 */
@Service
public class CommentServiceImpl implements CommentService {

    private static final int MAX_CONTENT_LENGTH = 1000;
    private static final int ARTICLE_PUBLISHED = 2;

    private final SysCommentMapper commentMapper;
    private final SysArticleMapper articleMapper;
    private final CmsCacheManager cacheManager;
    private final SystemConfigService configService;

    public CommentServiceImpl(SysCommentMapper commentMapper,
                              SysArticleMapper articleMapper,
                              CmsCacheManager cacheManager,
                              SystemConfigService configService) {
        this.commentMapper = commentMapper;
        this.articleMapper = articleMapper;
        this.cacheManager = cacheManager;
        this.configService = configService;
    }

    @Override
    public PageResult<CommentVO> page(CommentQueryDTO query) {
        if (query == null) {
            query = new CommentQueryDTO();
        }
        long pageNum = Math.max(1L, query.getPageNum());
        long pageSize = Math.min(100L, Math.max(1L, query.getPageSize()));
        if (query.getStatus() != null && CommentStatus.of(query.getStatus()) == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评论状态不合法");
        }
        query.setKeyword(trimToNull(query.getKeyword()));
        Page<CommentVO> page = new Page<>(pageNum, pageSize);
        PageResult<CommentVO> result = PageResult.of(commentMapper.selectCommentPage(page, query));
        result.getRecords().forEach(record -> record.setStatusText(CommentStatus.labelOf(record.getStatus())));
        return result;
    }

    @Override
    @Transactional
    public Long create(CommentFormDTO dto, LoginUser current, String ip) {
        requireLogin(current);
        if (!configService.getBoolean("content.comment.enabled", true)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评论功能已关闭，请联系管理员");
        }
        if (dto.getArticleId() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择评论的文章");
        }
        SysArticle article = articleMapper.selectById(dto.getArticleId());
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "文章不存在");
        }
        if (article.getStatus() == null || article.getStatus() != ARTICLE_PUBLISHED) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "仅已发布文章可以评论");
        }
        String content = requireContent(dto.getContent());
        Long parentId = dto.getParentId();
        if (parentId != null) {
            SysComment parent = commentMapper.selectById(parentId);
            if (parent == null) {
                throw new BusinessException(ResultCode.NOT_FOUND, "被回复的评论不存在");
            }
            if (!dto.getArticleId().equals(parent.getArticleId())) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "被回复的评论不属于同一篇文章");
            }
            if (parent.getStatus() != null && parent.getStatus() == CommentStatus.REJECTED.getCode()) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "不能回复已拒绝的评论");
            }
        }

        SysComment comment = new SysComment();
        comment.setArticleId(dto.getArticleId());
        comment.setParentId(parentId);
        comment.setUserId(current.getUserId());
        comment.setContent(content);
        comment.setStatus(CommentStatus.PENDING.getCode());
        comment.setIp(normalizeIp(ip));
        commentMapper.insert(comment);
        evictDashboardCache();
        return comment.getId();
    }

    @Override
    @Transactional
    public void audit(Long id, CommentAuditDTO dto, LoginUser current) {
        requireLogin(current);
        SysComment comment = requireComment(id);
        if (comment.getStatus() == null || comment.getStatus() != CommentStatus.PENDING.getCode()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "仅待审核评论可以审核");
        }
        boolean approved = Boolean.TRUE.equals(dto.getApproved());
        String remark = trimToNull(dto.getRemark());
        if (!approved && remark == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "拒绝评论时必须填写审核意见");
        }
        if (approved && remark == null) {
            remark = "审核通过";
        }
        int status = approved ? CommentStatus.APPROVED.getCode() : CommentStatus.REJECTED.getCode();
        int rows = commentMapper.audit(id, status, current.getUserId(), remark);
        if (rows == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "评论状态已变更，请刷新后重试");
        }
        if (approved) {
            commentMapper.updateArticleCommentCount(comment.getArticleId(), 1);
        }
        evictDashboardCache();
    }

    @Override
    @Transactional
    public void delete(Long id, LoginUser current) {
        requireLogin(current);
        SysComment comment = requireComment(id);
        if (commentMapper.countReplies(id) > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "该评论存在回复，请先删除回复");
        }
        int rows = commentMapper.logicDelete(id);
        if (rows == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "评论已被删除或不存在");
        }
        if (comment.getStatus() != null && comment.getStatus() == CommentStatus.APPROVED.getCode()) {
            commentMapper.updateArticleCommentCount(comment.getArticleId(), -1);
        }
        evictDashboardCache();
    }

    /** 评论数变化会影响看板概览与趋势，事务提交后再清一次避免脏读。 */
    private void evictDashboardCache() {
        cacheManager.evictDashboard();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    cacheManager.evictDashboard();
                }
            });
        }
    }

    private SysComment requireComment(Long id) {
        if (id == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评论 ID 不能为空");
        }
        SysComment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "评论不存在");
        }
        return comment;
    }

    private void requireLogin(LoginUser current) {
        if (current == null || current.getUserId() == null) {
            throw new UnauthorizedException();
        }
    }

    private String requireContent(String content) {
        String value = content == null ? "" : content.trim();
        if (value.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "评论内容不能为空");
        }
        if (value.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "评论内容不能超过 " + MAX_CONTENT_LENGTH + " 个字符");
        }
        return value;
    }

    private String normalizeIp(String ip) {
        String value = trimToNull(ip);
        return value != null && value.length() > 45 ? value.substring(0, 45) : value;
    }

    private String trimToNull(String text) {
        if (text == null) {
            return null;
        }
        String value = text.trim();
        return value.isEmpty() ? null : value;
    }
}
