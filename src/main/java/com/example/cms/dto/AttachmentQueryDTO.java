package com.example.cms.dto;

/**
 * 附件分页查询入参：按文章 ID 与原始文件名 / 文章标题关键字筛选。
 */
public class AttachmentQueryDTO {

    private Long articleId;

    private String keyword;

    private long pageNum = 1L;

    private long pageSize = 10L;

    public Long getArticleId() {
        return articleId;
    }

    public void setArticleId(Long articleId) {
        this.articleId = articleId;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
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
