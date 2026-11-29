package com.example.cms.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 配置分组，对应管理页的一张卡片。
 */
public class ConfigGroupVO {

    private String group;
    private String groupLabel;
    private List<ConfigItemVO> items = new ArrayList<>();

    public String getGroup() {
        return group;
    }

    public void setGroup(String group) {
        this.group = group;
    }

    public String getGroupLabel() {
        return groupLabel;
    }

    public void setGroupLabel(String groupLabel) {
        this.groupLabel = groupLabel;
    }

    public List<ConfigItemVO> getItems() {
        return items;
    }

    public void setItems(List<ConfigItemVO> items) {
        this.items = items == null ? new ArrayList<>() : items;
    }
}
