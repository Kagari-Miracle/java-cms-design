package com.example.cms.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 文章批量操作入参（批量发布 / 批量下架）。
 */
public class ArticleBatchDTO {

    @NotEmpty(message = "请选择要操作的文章")
    @Size(max = 100, message = "单次最多操作 100 篇文章")
    private List<Long> ids;

    public List<Long> getIds() {
        return ids;
    }

    public void setIds(List<Long> ids) {
        this.ids = ids;
    }
}
