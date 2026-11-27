package com.example.cms.dto;

/**
 * 用户分页查询入参。pageSize 由服务层限制在 1-100。
 */
public class UserQueryDTO {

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
