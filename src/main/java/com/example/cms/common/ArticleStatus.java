package com.example.cms.common;

/**
 * 文章状态枚举。与 sys_article.status 的取值一一对应，集中管理状态码与中文名称。
 */
public enum ArticleStatus {

    DRAFT(0, "草稿"),
    PENDING(1, "待审核"),
    PUBLISHED(2, "已发布"),
    OFFLINE(3, "已下架"),
    REJECTED(4, "已驳回");

    private final int code;
    private final String label;

    ArticleStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    /**
     * 按状态码查找枚举，未知状态返回 null，由调用方决定如何提示。
     */
    public static ArticleStatus of(Integer code) {
        if (code == null) {
            return null;
        }
        for (ArticleStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return null;
    }

    /**
     * 状态码转中文名，未知状态统一显示为“未知”。
     */
    public static String labelOf(Integer code) {
        ArticleStatus status = of(code);
        return status == null ? "未知" : status.label;
    }
}
