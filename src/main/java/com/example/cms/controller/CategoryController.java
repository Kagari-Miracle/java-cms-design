package com.example.cms.controller;

import com.example.cms.aspect.LogOperation;
import com.example.cms.aspect.RequirePermission;
import com.example.cms.common.Result;
import com.example.cms.dto.CategoryFormDTO;
import com.example.cms.dto.CategorySortDTO;
import com.example.cms.service.CategoryService;
import com.example.cms.vo.CategoryTreeVO;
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
 * 多级分类接口。查询返回整棵树，写操作按 category:* 权限码做接口级校验。
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    @RequirePermission("category:query")
    public Result<List<CategoryTreeVO>> tree(
            @RequestParam(value = "status", required = false) Integer status) {
        return Result.success(categoryService.tree(status));
    }

    @GetMapping("/{id}")
    @RequirePermission("category:query")
    public Result<CategoryTreeVO> detail(@PathVariable("id") Long id) {
        return Result.success(categoryService.detail(id));
    }

    @PostMapping
    @RequirePermission("category:add")
    @LogOperation(module = "分类管理", value = "新增分类")
    public Result<Long> create(@Valid @RequestBody CategoryFormDTO dto) {
        return Result.success("新增成功", categoryService.create(dto));
    }

    @PutMapping
    @RequirePermission("category:edit")
    @LogOperation(module = "分类管理", value = "编辑分类")
    public Result<Void> update(@Valid @RequestBody CategoryFormDTO dto) {
        categoryService.update(dto);
        return Result.success();
    }

    @PutMapping("/{id}/status")
    @RequirePermission("category:edit")
    @LogOperation(module = "分类管理", value = "切换分类状态")
    public Result<Void> changeStatus(@PathVariable("id") Long id,
                                     @RequestParam("status") Integer status) {
        categoryService.changeStatus(id, status);
        return Result.success();
    }

    @PutMapping("/sort")
    @RequirePermission("category:sort")
    @LogOperation(module = "分类管理", value = "分类排序")
    public Result<Void> sort(@RequestBody List<CategorySortDTO> items) {
        categoryService.sort(items);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @RequirePermission("category:delete")
    @LogOperation(module = "分类管理", value = "删除分类")
    public Result<Void> delete(@PathVariable("id") Long id) {
        categoryService.delete(id);
        return Result.success();
    }
}
