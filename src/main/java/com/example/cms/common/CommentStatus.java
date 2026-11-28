package com.example.cms.common;

/**
 * 评论审核状态。0 待审核，1 通过，2 拒绝。
 */
public enum CommentStatus {

    PENDING(0, "待审核"),
    APPROVED(1, "已通过"),
    REJECTED(2, "已拒绝");

    private final int code;
    private final String label;

    CommentStatus(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int getCode() {
        return code;
    }

    public String getLabel() {
        return label;
    }

    /** 按状态码取中文名，未知状态返回“未知”。 */
    public static String labelOf(Integer code) {
        if (code != null) {
            for (CommentStatus status : values()) {
                if (status.code == code) {
                    return status.label;
                }
            }
        }
        return "未知";
    }

    /** 按状态码取枚举，非法值返回 null，供服务层做参数校验。 */
    public static CommentStatus of(Integer code) {
        if (code != null) {
            for (CommentStatus status : values()) {
                if (status.code == code) {
                    return status;
                }
            }
        }
        return null;
    }
}
