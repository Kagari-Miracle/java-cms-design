package com.example.cms.dto;

/**
 * 用户角色名称汇总，用于列表页批量填充，避免逐行查询造成 N+1。
 */
public class UserRoleSummary {

    private Long userId;
    private String roleNames;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getRoleNames() {
        return roleNames;
    }

    public void setRoleNames(String roleNames) {
        this.roleNames = roleNames;
    }
}
