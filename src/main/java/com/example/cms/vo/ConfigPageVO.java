package com.example.cms.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 配置管理页数据：文件路径、加载时间与分组配置。
 */
public class ConfigPageVO {

    private String filePath;
    private String loadedAt;
    private List<ConfigGroupVO> groups = new ArrayList<>();

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getLoadedAt() {
        return loadedAt;
    }

    public void setLoadedAt(String loadedAt) {
        this.loadedAt = loadedAt;
    }

    public List<ConfigGroupVO> getGroups() {
        return groups;
    }

    public void setGroups(List<ConfigGroupVO> groups) {
        this.groups = groups == null ? new ArrayList<>() : groups;
    }
}
