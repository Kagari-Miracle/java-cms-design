package com.example.cms.dto;

/**
 * 文章分页查询入参。
 * <p>
 * keyword 对标题与摘要做模糊匹配；categoryId 配合 includeChildren 可连同子分类一起查询；
 * sortBy 仅允许 createTime / updateTime / publishTime / viewCount / commentCount，
 * sortOrder 仅允许 asc / desc，服务层做白名单校验，防止排序字段注入。
 * 时间为 yyyy-MM-dd 或 yyyy-MM-dd HH:mm:ss 字符串，由服务层解析。
 */
public class ArticleQueryDTO {

    private String keyword;

    private Long categoryId;

    /** 是否包含子分类的文章，默认只查当前分类。 */
    private boolean includeChildren;

    /** 按标签过滤，匹配文章标签关联表。 */
    private Long tagId;

    private Integer status;

    private Long authorId;

    private Integer isTop;

    private String startTime;

    private String endTime;

    private String sortBy = "createTime";

    private String sortOrder = "desc";

    private long pageNum = 1L;

    private long pageSize = 10L;

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public boolean isIncludeChildren() {
        return includeChildren;
    }

    public void setIncludeChildren(boolean includeChildren) {
        this.includeChildren = includeChildren;
    }

    public Long getTagId() {
        return tagId;
    }

    public void setTagId(Long tagId) {
        this.tagId = tagId;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Long getAuthorId() {
        return authorId;
    }

    public void setAuthorId(Long authorId) {
        this.authorId = authorId;
    }

    public Integer getIsTop() {
        return isTop;
    }

    public void setIsTop(Integer isTop) {
        this.isTop = isTop;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public String getSortBy() {
        return sortBy;
    }

    public void setSortBy(String sortBy) {
        this.sortBy = sortBy;
    }

    public String getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(String sortOrder) {
        this.sortOrder = sortOrder;
    }

    public long getPageNum() {
        return pageNum;
    }

    public void setPageNum(long pageNum) {
        this.pageNum = pageNum;
    }

    public long getPageSize() {
        return pageSize;
    }

    public void setPageSize(long pageSize) {
        this.pageSize = pageSize;
    }
}
