package com.example.cms.vo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 单个 REST 接口的说明。由 {@code ApiDocCatalog} 以代码方式维护，
 * 页面渲染与 OpenAPI 文档生成共用同一份数据，避免清单与实现脱节。
 */
public class ApiEndpointVO {

    /** 所属模块，同时作为 OpenAPI 的 tag 与 Apifox 目录名。 */
    private final String module;
    private final String name;
    private final String method;
    private final String path;
    private final List<ApiParameterVO> parameters = new ArrayList<>();
    private String permission = "";
    private String description = "";
    private String requestExample = "";
    private String requestType = "";
    private boolean open;

    public ApiEndpointVO(String module, String name, String method, String path) {
        this.module = module;
        this.name = name;
        this.method = method;
        this.path = path;
    }

    /** 设置接口所需权限码；留空表示登录即可访问。 */
    public ApiEndpointVO permission(String permission) {
        this.permission = permission == null ? "" : permission;
        return this;
    }

    public ApiEndpointVO description(String description) {
        this.description = description == null ? "" : description;
        return this;
    }

    /** 标注为公开接口，登录拦截器不校验会话。 */
    public ApiEndpointVO open() {
        this.open = true;
        return this;
    }

    /** 设置 JSON 请求体示例。 */
    public ApiEndpointVO json(String example) {
        this.requestType = "application/json";
        this.requestExample = example;
        return this;
    }

    /** 设置 multipart 表单字段说明。 */
    public ApiEndpointVO multipart(String example) {
        this.requestType = "multipart/form-data";
        this.requestExample = example;
        return this;
    }

    public ApiEndpointVO query(String name, String type, boolean required, String description) {
        parameters.add(new ApiParameterVO(name, "query", required, type, description));
        return this;
    }

    public ApiEndpointVO pathParam(String name, String type, String description) {
        parameters.add(new ApiParameterVO(name, "path", true, type, description));
        return this;
    }

    public String getModule() {
        return module;
    }

    public String getName() {
        return name;
    }

    public String getMethod() {
        return method;
    }

    public String getPath() {
        return path;
    }

    public String getPermission() {
        return permission;
    }

    public String getDescription() {
        return description;
    }

    public String getRequestExample() {
        return requestExample;
    }

    public String getRequestType() {
        return requestType;
    }

    public boolean isOpen() {
        return open;
    }

    public boolean isHasBody() {
        return !requestExample.isEmpty();
    }

    public boolean isMultipart() {
        return "multipart/form-data".equals(requestType);
    }

    public List<ApiParameterVO> getParameters() {
        return Collections.unmodifiableList(parameters);
    }
}
