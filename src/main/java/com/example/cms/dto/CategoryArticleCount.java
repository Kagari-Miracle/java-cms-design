package com.example.cms.dto;

/**
 * 分类下的文章数量，用于分类树展示与删除前引用提示。
 */
public class CategoryArticleCount {

    private Long categoryId;

    private Long articleCount;

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Long getArticleCount() {
        return articleCount;
    }

    public void setArticleCount(Long articleCount) {
        this.articleCount = articleCount;
    }
}
