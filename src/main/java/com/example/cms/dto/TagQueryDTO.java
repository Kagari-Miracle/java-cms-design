package com.example.cms.dto;

/**
 * 标签分页查询入参：keyword 对名称与说明做模糊匹配，status 精确过滤。
 */
public class TagQueryDTO {

    private String keyword;

    private Integer status;

    private long pageNum = 1L;

    private long pageSize = 10L;

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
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
