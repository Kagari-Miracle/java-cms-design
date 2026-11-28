package com.example.cms.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 评论审核入参。approved 为 false 时必须填写驳回原因。
 */
public class CommentAuditDTO {

    @NotNull(message = "请选择审核结果")
    private Boolean approved;

    @Size(max = 500, message = "审核意见不能超过 500 个字符")
    private String remark;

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
}
