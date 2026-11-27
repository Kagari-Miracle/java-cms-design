package com.example.cms.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 文章审核入参。version 用于乐观锁，审核过程中文章被他人修改会提示刷新。
 */
public class ArticleAuditDTO {

    @NotNull(message = "请选择审核结果")
    private Boolean approved;

    /** 审核意见；驳回时必填。 */
    @Size(max = 500, message = "审核意见不能超过 500 个字符")
    private String remark;

    @NotNull(message = "缺少版本号，请刷新后重试")
    private Integer version;

    public Boolean getApproved() {
        return approved;
    }

    public void setApproved(Boolean approved) {
        this.approved = approved;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }
}
