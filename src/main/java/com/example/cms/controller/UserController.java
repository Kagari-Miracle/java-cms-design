package com.example.cms.controller;

import com.example.cms.aspect.LogOperation;
import com.example.cms.aspect.PermissionAspect;
import com.example.cms.aspect.RequirePermission;
import com.example.cms.common.PageResult;
import com.example.cms.common.Result;
import com.example.cms.dto.AssignRolesDTO;
import com.example.cms.dto.LoginUser;
import com.example.cms.dto.ResetPasswordDTO;
import com.example.cms.dto.UserFormDTO;
import com.example.cms.dto.UserQueryDTO;
import com.example.cms.dto.UserVO;
import com.example.cms.service.UserService;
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
 * 用户管理接口。
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @RequirePermission("user:query")
    public Result<PageResult<UserVO>> page(UserQueryDTO query) {
        return Result.success(userService.page(query));
    }

    @GetMapping("/{id}")
    @RequirePermission("user:query")
    public Result<UserVO> detail(@PathVariable("id") Long id) {
        return Result.success(userService.detail(id));
    }

    @PostMapping
    @RequirePermission("user:add")
    @LogOperation(module = "用户管理", value = "新增用户")
    public Result<Long> create(@Valid @RequestBody UserFormDTO dto) {
        return Result.success("新增成功", userService.create(dto));
    }

    @PutMapping
    @RequirePermission("user:edit")
    @LogOperation(module = "用户管理", value = "编辑用户")
    public Result<Void> update(@Valid @RequestBody UserFormDTO dto) {
        userService.update(dto);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @RequirePermission("user:delete")
    @LogOperation(module = "用户管理", value = "删除用户")
    public Result<Void> delete(@PathVariable("id") Long id) {
        LoginUser current = PermissionAspect.currentUser();
        userService.delete(id, current == null ? null : current.getUserId());
        return Result.success();
    }

    @PutMapping("/{id}/password")
    @RequirePermission("user:resetPwd")
    @LogOperation(module = "用户管理", value = "重置密码")
    public Result<Void> resetPassword(@PathVariable("id") Long id,
                                      @Valid @RequestBody ResetPasswordDTO dto) {
        userService.resetPassword(id, dto.getNewPassword());
        return Result.success("密码已重置", null);
    }

    @GetMapping("/{id}/roles")
    @RequirePermission("user:query")
    public Result<List<Long>> roleIds(@PathVariable("id") Long id) {
        return Result.success(userService.roleIds(id));
    }

    @PutMapping("/{id}/roles")
    @RequirePermission("user:assignRole")
    @LogOperation(module = "用户管理", value = "分配角色")
    public Result<Void> assignRoles(@PathVariable("id") Long id,
                                    @Valid @RequestBody AssignRolesDTO dto) {
        userService.assignRoles(id, dto.getRoleIds());
        return Result.success();
    }
}
