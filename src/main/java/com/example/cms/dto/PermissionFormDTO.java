package com.example.cms.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 权限（含菜单）新增 / 编辑入参。
 */
public class PermissionFormDTO {

    private Long id;

    private Long parentId = 0L;

    @NotBlank(message = "权限标识不能为空")
    @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9:_-]{1,99}$", message = "权限标识格式不正确")
    private String permCode;

    @NotBlank(message = "权限名称不能为空")
    @Size(max = 50, message = "权限名称不能超过 50 个字符")
    private String permName;

    @NotNull(message = "权限类型不能为空")
    @Min(value = 1, message = "权限类型只能为 1/2/3")
    @Max(value = 3, message = "权限类型只能为 1/2/3")
    private Integer permType;

    @Size(max = 200, message = "路由地址不能超过 200 个字符")
    private String path;

    @Size(max = 200, message = "组件路径不能超过 200 个字符")
    private String component;

    @Size(max = 10, message = "HTTP 方法过长")
    private String httpMethod;

    @Size(max = 50, message = "图标名过长")
    private String icon;

    private Integer sort = 0;

    @Min(value = 0, message = "可见标记只能为 0 或 1")
    @Max(value = 1, message = "可见标记只能为 0 或 1")
    private Integer visible = 1;

    @Min(value = 0, message = "状态只能为 0 或 1")
    @Max(value = 1, message = "状态只能为 0 或 1")
    private Integer status = 1;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getPermCode() {
        return permCode;
    }

    public void setPermCode(String permCode) {
        this.permCode = permCode;
    }

    public String getPermName() {
        return permName;
    }

    public void setPermName(String permName) {
        this.permName = permName;
    }

    public Integer getPermType() {
        return permType;
    }

    public void setPermType(Integer permType) {
        this.permType = permType;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public String getComponent() {
        return component;
    }

    public void setComponent(String component) {
        this.component = component;
    }

    public String getHttpMethod() {
        return httpMethod;
    }

    public void setHttpMethod(String httpMethod) {
        this.httpMethod = httpMethod;
    }

    public String getIcon() {
        return icon;
    }

    public void setIcon(String icon) {
        this.icon = icon;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }

    public Integer getVisible() {
        return visible;
    }

    public void setVisible(Integer visible) {
        this.visible = visible;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }
}
