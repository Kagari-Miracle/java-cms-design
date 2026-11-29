package com.example.cms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.ArrayList;
import java.util.List;

/**
 * 批量保存配置入参。
 */
public class ConfigSaveDTO {

    @NotEmpty(message = "请至少提交一项配置")
    @Valid
    private List<ConfigItemDTO> items = new ArrayList<>();

    public List<ConfigItemDTO> getItems() {
        return items;
    }

    public void setItems(List<ConfigItemDTO> items) {
        this.items = items == null ? new ArrayList<>() : items;
    }
}
