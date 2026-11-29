package com.example.cms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 单项配置更新入参。
 */
public class ConfigItemDTO {

    @NotBlank(message = "配置键不能为空")
    private String key;

    @Size(max = 500, message = "配置值不能超过 500 个字符")
    private String value;

    public String getKey() {
        return key;
    }

    public void setKey(String key) {
        this.key = key;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }
}
