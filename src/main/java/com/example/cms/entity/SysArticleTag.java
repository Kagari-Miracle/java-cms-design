package com.example.cms.entity;

import com.baomidou.mybatisplus.annotation.TableName;

import java.time.LocalDateTime;

/**
 * 文章-标签关联表 sys_article_tag。
 * 使用 (article_id, tag_id) 联合主键，所有读写走 Mapper XML 中的显式 SQL。
 */
@TableName("sys_article_tag")
public class SysArticleTag {

    private Long articleId;

    private Long tagId;

    private LocalDateTime createTime;

    public Long getArticleId() {
        return articleId;
    }

    public void setArticleId(Long articleId) {
        this.articleId = articleId;
    }

    public Long getTagId() {
        return tagId;
    }

    public void setTagId(Long tagId) {
        this.tagId = tagId;
    }

    public LocalDateTime getCreateTime() {
        return createTime;
    }

    public void setCreateTime(LocalDateTime createTime) {
        this.createTime = createTime;
    }
}
