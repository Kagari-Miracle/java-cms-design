package com.example.cms.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 定时任务启停入参。
 */
public class JobToggleDTO {

    @NotNull(message = "请指定启用或停用")
    private Boolean enabled;

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }
}
