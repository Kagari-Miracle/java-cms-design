package com.example.cms.vo;

/**
 * 看板趋势点：一天一行。服务层会把数据库缺失的日期补成 0，
 * 保证前端图表横轴连续。
 */
public class TrendPointVO {

    /** yyyy-MM-dd */
    private String date;
    /** 当天新建文章数 */
    private long created;
    /** 当天发布文章数 */
    private long published;
    /** 当天新增评论数 */
    private long comments;

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public long getCreated() {
        return created;
    }

    public void setCreated(long created) {
        this.created = created;
    }

    public long getPublished() {
        return published;
    }

    public void setPublished(long published) {
        this.published = published;
    }

    public long getComments() {
        return comments;
    }

    public void setComments(long comments) {
        this.comments = comments;
    }
}
