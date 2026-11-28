package com.example.cms.vo;

import java.util.List;

/**
 * 文章详情，在列表字段基础上补充正文与标签 ID，供编辑页回填。
 */
public class ArticleDetailVO extends ArticleVO {

    private String content;

    /** 分类层级路径，便于在详情页展示文章归属的完整层级。 */
    private String categoryPath;

    /** 已绑定标签 ID，编辑页用于回填多选框。 */
    private List<Long> tagIds;

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getCategoryPath() {
        return categoryPath;
    }

    public void setCategoryPath(String categoryPath) {
        this.categoryPath = categoryPath;
    }

    public List<Long> getTagIds() {
        return tagIds;
    }

    public void setTagIds(List<Long> tagIds) {
        this.tagIds = tagIds;
    }
}
