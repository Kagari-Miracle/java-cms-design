package com.example.cms.dto;

import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 分配权限入参。
 */
public class AssignPermissionsDTO {

    @NotNull(message = "权限列表不能为空")
    private List<Long> permissionIds;

    public List<Long> getPermissionIds() {
        return permissionIds;
    }

    public void setPermissionIds(List<Long> permissionIds) {
        this.permissionIds = permissionIds;
    }
}
