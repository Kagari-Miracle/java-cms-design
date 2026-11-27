package com.example.cms.controller;

import com.example.cms.aspect.LogOperation;
import com.example.cms.aspect.RequirePermission;
import com.example.cms.common.Result;
import com.example.cms.dto.AssignPermissionsDTO;
import com.example.cms.dto.RoleFormDTO;
import com.example.cms.entity.SysRole;
import com.example.cms.service.RoleService;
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
 * 角色管理接口。
 */
@RestController
@RequestMapping("/api/roles")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    @RequirePermission("role:query")
    public Result<List<SysRole>> list() {
        return Result.success(roleService.listEnabled());
    }

    /** 供用户分配角色时下拉使用，登录即可访问。 */
    @GetMapping("/options")
    public Result<List<SysRole>> options() {
        return Result.success(roleService.listEnabled());
    }

    @GetMapping("/{id}")
    @RequirePermission("role:query")
    public Result<SysRole> detail(@PathVariable("id") Long id) {
        return Result.success(roleService.detail(id));
    }

    @PostMapping
    @RequirePermission("role:add")
    @LogOperation(module = "角色管理", value = "新增角色")
    public Result<Long> create(@Valid @RequestBody RoleFormDTO dto) {
        return Result.success("新增成功", roleService.create(dto));
    }

    @PutMapping
    @RequirePermission("role:edit")
    @LogOperation(module = "角色管理", value = "编辑角色")
    public Result<Void> update(@Valid @RequestBody RoleFormDTO dto) {
        roleService.update(dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @RequirePermission("role:delete")
    @LogOperation(module = "角色管理", value = "删除角色")
    public Result<Void> delete(@PathVariable("id") Long id) {
        roleService.delete(id);
        return Result.success();
    }

    @GetMapping("/{id}/permissions")
    @RequirePermission("role:query")
    public Result<List<Long>> permissionIds(@PathVariable("id") Long id) {
        return Result.success(roleService.permissionIds(id));
    }

    @PutMapping("/{id}/permissions")
    @RequirePermission("role:assignPerm")
    @LogOperation(module = "角色管理", value = "分配权限")
    public Result<Void> assignPermissions(@PathVariable("id") Long id,
                                          @Valid @RequestBody AssignPermissionsDTO dto) {
        roleService.assignPermissions(id, dto.getPermissionIds());
        return Result.success();
    }
}
