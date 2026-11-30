package com.example.cms.vo;

import java.util.List;

/**
 * 按模块聚合的接口分组。
 */
public class ApiModuleVO {

    private final String name;
    private final List<ApiEndpointVO> endpoints;

    public ApiModuleVO(String name, List<ApiEndpointVO> endpoints) {
        this.name = name;
        this.endpoints = endpoints;
    }

    public String getName() {
        return name;
    }

    public List<ApiEndpointVO> getEndpoints() {
        return endpoints;
    }
}
