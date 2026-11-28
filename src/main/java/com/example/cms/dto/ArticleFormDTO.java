package com.example.cms.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * 文章新增 / 编辑入参。新增时忽略 id / version；编辑时 version 必填，用于乐观锁。
 * tagIds 为文章标签，编辑时服务层会先清空旧关联再重建。
 */
public class ArticleFormDTO {

    private Long id;

    @NotBlank(message = "文章标题不能为空")
    @Size(max = 200, message = "文章标题不能超过 200 个字符")
    private String title;

    @Size(max = 500, message = "文章摘要不能超过 500 个字符")
    private String summary;

    @NotBlank(message = "文章正文不能为空")
    private String content;

    @Size(max = 300, message = "封面地址不能超过 300 个字符")
    private String cover;

    @NotNull(message = "请选择文章分类")
    private Long categoryId;

    @Min(value = 0, message = "置顶标记只能为 0 或 1")
    @Max(value = 1, message = "置顶标记只能为 0 或 1")
    private Integer isTop = 0;

    /** 文章标签 ID 集合，最多 10 个。 */
    @Size(max = 10, message = "单篇文章最多选择 10 个标签")
    private List<Long> tagIds;

    private Integer version;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getCover() {
        return cover;
    }

    public void setCover(String cover) {
        this.cover = cover;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public Integer getIsTop() {
        return isTop;
    }

    public void setIsTop(Integer isTop) {
        this.isTop = isTop;
    }

    public List<Long> getTagIds() {
        return tagIds;
    }

    public void setTagIds(List<Long> tagIds) {
        this.tagIds = tagIds;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }
}
