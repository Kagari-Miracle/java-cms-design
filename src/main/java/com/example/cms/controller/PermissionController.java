package com.example.cms.controller;

import com.example.cms.aspect.LogOperation;
import com.example.cms.aspect.RequirePermission;
import com.example.cms.common.Result;
import com.example.cms.dto.PermissionFormDTO;
import com.example.cms.entity.SysPermission;
import com.example.cms.service.PermissionService;
import com.example.cms.vo.MenuVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 权限 / 菜单管理接口。
 */
@RestController
@RequestMapping("/api/permissions")
public class PermissionController {

    private final PermissionService permissionService;

    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @GetMapping
    @RequirePermission("permission:query")
    public Result<List<SysPermission>> list() {
        return Result.success(permissionService.listAll());
    }

    @GetMapping("/tree")
    @RequirePermission("permission:query")
    public Result<List<MenuVO>> tree() {
        return Result.success(permissionService.tree());
    }

    @GetMapping("/{id}")
    @RequirePermission("permission:query")
    public Result<SysPermission> detail(@PathVariable("id") Long id) {
        return Result.success(permissionService.detail(id));
    }

    @PostMapping
    @RequirePermission("permission:add")
    @LogOperation(module = "权限管理", value = "新增权限")
    public Result<Long> create(@Valid @RequestBody PermissionFormDTO dto) {
        return Result.success("新增成功", permissionService.create(dto));
    }

    @PutMapping
    @RequirePermission("permission:edit")
    @LogOperation(module = "权限管理", value = "编辑权限")
    public Result<Void> update(@Valid @RequestBody PermissionFormDTO dto) {
        permissionService.update(dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @RequirePermission("permission:delete")
    @LogOperation(module = "权限管理", value = "删除权限")
    public Result<Void> delete(@PathVariable("id") Long id) {
        permissionService.delete(id);
        return Result.success();
    }
}
