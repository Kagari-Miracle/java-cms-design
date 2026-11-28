package com.example.cms.controller;

import com.example.cms.aspect.LogOperation;
import com.example.cms.aspect.RequirePermission;
import com.example.cms.common.PageResult;
import com.example.cms.common.Result;
import com.example.cms.dto.TagFormDTO;
import com.example.cms.dto.TagMergeDTO;
import com.example.cms.dto.TagQueryDTO;
import com.example.cms.service.TagService;
import com.example.cms.vo.ArticleVO;
import com.example.cms.vo.TagVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 标签接口：增删改查、选项列表、合并与按标签查文章。
 */
@RestController
@RequestMapping("/api/tags")
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping
    @RequirePermission("tag:query")
    public Result<PageResult<TagVO>> page(TagQueryDTO query) {
        return Result.success(tagService.page(query));
    }

    @GetMapping("/options")
    @RequirePermission("tag:query")
    public Result<List<TagVO>> options() {
        return Result.success(tagService.options());
    }

    @GetMapping("/{id}/articles")
    @RequirePermission("tag:query")
    public Result<PageResult<ArticleVO>> articles(
            @PathVariable("id") Long id,
            @RequestParam(value = "pageNum", defaultValue = "1") long pageNum,
            @RequestParam(value = "pageSize", defaultValue = "10") long pageSize) {
        return Result.success(tagService.articlesByTag(id, pageNum, pageSize));
    }

    @PostMapping
    @RequirePermission("tag:add")
    @LogOperation(module = "标签管理", value = "新增标签")
    public Result<Long> create(@Valid @RequestBody TagFormDTO dto) {
        return Result.success("新增成功", tagService.create(dto));
    }

    @PutMapping
    @RequirePermission("tag:edit")
    @LogOperation(module = "标签管理", value = "编辑标签")
    public Result<Void> update(@Valid @RequestBody TagFormDTO dto) {
        tagService.update(dto);
        return Result.success();
    }

    @PutMapping("/{id}/merge")
    @RequirePermission("tag:merge")
    @LogOperation(module = "标签管理", value = "合并标签")
    public Result<Void> merge(@PathVariable("id") Long id,
                              @Valid @RequestBody TagMergeDTO dto) {
        tagService.merge(id, dto.getTargetId());
        return Result.success("合并成功", null);
    }

    @DeleteMapping("/{id}")
    @RequirePermission("tag:delete")
    @LogOperation(module = "标签管理", value = "删除标签")
    public Result<Void> delete(@PathVariable("id") Long id) {
        tagService.delete(id);
        return Result.success();
    }
}
