package com.example.cms.vo;

import java.util.List;

/**
 * 接口文档页面的数据：接口总数、模块分组与生成时间。
 */
public class ApiDocPageVO {

    private final int total;
    private final int moduleCount;
    private final List<ApiModuleVO> modules;
    private final String generatedAt;

    public ApiDocPageVO(int total, int moduleCount, List<ApiModuleVO> modules, String generatedAt) {
        this.total = total;
        this.moduleCount = moduleCount;
        this.modules = modules;
        this.generatedAt = generatedAt;
    }

    public int getTotal() {
        return total;
    }

    public int getModuleCount() {
        return moduleCount;
    }

    public List<ApiModuleVO> getModules() {
        return modules;
    }

    public String getGeneratedAt() {
        return generatedAt;
    }
}
