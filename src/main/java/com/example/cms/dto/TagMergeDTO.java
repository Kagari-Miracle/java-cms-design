package com.example.cms.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 标签合并入参：把路径中的源标签合并到 targetId。
 */
public class TagMergeDTO {

    @NotNull(message = "请选择要合并到的目标标签")
    private Long targetId;

    public Long getTargetId() {
        return targetId;
    }

    public void setTargetId(Long targetId) {
        this.targetId = targetId;
    }
}
