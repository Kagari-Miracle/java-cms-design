package com.example.cms.vo;

/**
 * 分类文章分布。percent 为占全部文章数的百分比，由服务层计算。
 */
public class CategoryDistributionVO {

    private Long categoryId;
    private String categoryName;
    private long articleCount;
    private double percent;

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public long getArticleCount() {
        return articleCount;
    }

    public void setArticleCount(long articleCount) {
        this.articleCount = articleCount;
    }

    public double getPercent() {
        return percent;
    }

    public void setPercent(double percent) {
        this.percent = percent;
    }
}
