package com.example.cms.dto;

/**
 * 分类排序项。排序接口整体提交一组 id + sort，服务层按顺序逐条更新。
 */
public class CategorySortDTO {

    private Long id;

    private Integer sort;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getSort() {
        return sort;
    }

    public void setSort(Integer sort) {
        this.sort = sort;
    }
}
