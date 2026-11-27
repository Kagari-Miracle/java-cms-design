package com.example.cms.controller;

import com.example.cms.aspect.LogOperation;
import com.example.cms.aspect.PermissionAspect;
import com.example.cms.aspect.RequirePermission;
import com.example.cms.common.PageResult;
import com.example.cms.common.Result;
import com.example.cms.dto.ArticleAuditDTO;
import com.example.cms.dto.ArticleBatchDTO;
import com.example.cms.dto.ArticleFormDTO;
import com.example.cms.dto.ArticleQueryDTO;
import com.example.cms.dto.LoginUser;
import com.example.cms.service.ArticleService;
import com.example.cms.vo.ArticleDetailVO;
import com.example.cms.vo.ArticleVO;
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
 * 文章内容接口：草稿、提交审核、发布、下架、驳回与逻辑删除。
 */
@RestController
@RequestMapping("/api/articles")
public class ArticleController {

    private final ArticleService articleService;

    public ArticleController(ArticleService articleService) {
        this.articleService = articleService;
    }

    @GetMapping
    @RequirePermission("article:query")
    public Result<PageResult<ArticleVO>> page(ArticleQueryDTO query) {
        return Result.success(articleService.page(query));
    }

    @GetMapping("/{id}")
    @RequirePermission("article:query")
    public Result<ArticleDetailVO> detail(@PathVariable("id") Long id) {
        return Result.success(articleService.detail(id));
    }

    @PostMapping
    @RequirePermission("article:add")
    @LogOperation(module = "文章管理", value = "新增文章")
    public Result<Long> create(@Valid @RequestBody ArticleFormDTO dto) {
        LoginUser current = PermissionAspect.currentUser();
        return Result.success("新增成功", articleService.create(dto, current));
    }

    @PutMapping
    @RequirePermission("article:edit")
    @LogOperation(module = "文章管理", value = "编辑文章")
    public Result<Void> update(@Valid @RequestBody ArticleFormDTO dto) {
        LoginUser current = PermissionAspect.currentUser();
        articleService.update(dto, current);
        return Result.success();
    }

    @PutMapping("/{id}/submit")
    @RequirePermission("article:edit")
    @LogOperation(module = "文章管理", value = "提交审核")
    public Result<Void> submit(@PathVariable("id") Long id) {
        articleService.submit(id, PermissionAspect.currentUser());
        return Result.success("已提交审核", null);
    }

    @PutMapping("/batch/publish")
    @RequirePermission("article:publish")
    @LogOperation(module = "文章管理", value = "批量发布")
    public Result<Void> batchPublish(@Valid @RequestBody ArticleBatchDTO dto) {
        articleService.batchPublish(dto.getIds(), PermissionAspect.currentUser());
        return Result.success("发布成功", null);
    }

    @PutMapping("/batch/offline")
    @RequirePermission("article:offline")
    @LogOperation(module = "文章管理", value = "批量下架")
    public Result<Void> batchOffline(@Valid @RequestBody ArticleBatchDTO dto) {
        articleService.batchOffline(dto.getIds(), PermissionAspect.currentUser());
        return Result.success("下架成功", null);
    }

    @PutMapping("/{id}/audit")
    @RequirePermission("article:audit")
    @LogOperation(module = "文章管理", value = "审核文章")
    public Result<Void> audit(@PathVariable("id") Long id,
                              @Valid @RequestBody ArticleAuditDTO dto) {
        articleService.audit(id, dto, PermissionAspect.currentUser());
        return Result.success("审核完成", null);
    }

    @DeleteMapping("/{id}")
    @RequirePermission("article:delete")
    @LogOperation(module = "文章管理", value = "删除文章")
    public Result<Void> delete(@PathVariable("id") Long id) {
        articleService.delete(id, PermissionAspect.currentUser());
        return Result.success();
    }
}
