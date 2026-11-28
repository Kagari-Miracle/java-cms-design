package com.example.cms.controller;

import com.example.cms.aspect.LogOperation;
import com.example.cms.aspect.PermissionAspect;
import com.example.cms.aspect.RequirePermission;
import com.example.cms.common.PageResult;
import com.example.cms.common.Result;
import com.example.cms.dto.CommentAuditDTO;
import com.example.cms.dto.CommentFormDTO;
import com.example.cms.dto.CommentQueryDTO;
import com.example.cms.service.CommentService;
import com.example.cms.util.IpUtil;
import com.example.cms.vo.CommentVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 评论接口：发表、回复、分页查询、审核与删除。
 */
@RestController
@RequestMapping("/api/comments")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping
    @RequirePermission("comment:query")
    public Result<PageResult<CommentVO>> page(CommentQueryDTO query) {
        return Result.success(commentService.page(query));
    }

    @PostMapping
    @RequirePermission("comment:add")
    @LogOperation(module = "评论管理", value = "发表评论")
    public Result<Long> create(@Valid @RequestBody CommentFormDTO dto, HttpServletRequest request) {
        String ip = IpUtil.getClientIp(request);
        Long id = commentService.create(dto, PermissionAspect.currentUser(), ip);
        return Result.success("发表成功，等待审核", id);
    }

    @PutMapping("/{id}/audit")
    @RequirePermission("comment:audit")
    @LogOperation(module = "评论管理", value = "审核评论")
    public Result<Void> audit(@PathVariable("id") Long id,
                              @Valid @RequestBody CommentAuditDTO dto) {
        commentService.audit(id, dto, PermissionAspect.currentUser());
        return Result.success("审核完成", null);
    }

    @DeleteMapping("/{id}")
    @RequirePermission("comment:delete")
    @LogOperation(module = "评论管理", value = "删除评论")
    public Result<Void> delete(@PathVariable("id") Long id) {
        commentService.delete(id, PermissionAspect.currentUser());
        return Result.success();
    }
}
