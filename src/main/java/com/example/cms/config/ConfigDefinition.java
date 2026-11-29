package com.example.cms.config;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 系统配置项定义。
 * <p>
 * 项目约束不新增表，配置以属性文件持久化；这里集中声明可管理的键、
 * 分组、控件类型、默认值与敏感标记，避免前端或调用方出现拼写错误。
 */
public enum ConfigDefinition {

    SITE_NAME("site", "站点名称", "text", "企业级 CMS 内容管理系统",
            "显示在登录页与浏览器标题中的站点名称", false),
    SITE_DESCRIPTION("site", "站点描述", "text", "面向企业内容运营的内容管理平台",
            "用于登录页副标题与关于信息", false),
    SITE_ICP("site", "备案号", "text", "",
            "页脚展示的 ICP 备案号，可留空", false),

    CONTENT_PAGE_SIZE("content", "默认每页条数", "number", "10",
            "列表接口未显式传 pageSize 时的默认值", false),
    CONTENT_MAX_TAGS("content", "单篇最大标签数", "number", "10",
            "文章保存时允许绑定的标签上限", false),
    CONTENT_COMMENT_ENABLED("content", "评论功能开关", "boolean", "true",
            "关闭后前台新增评论接口直接返回业务错误", false),
    CONTENT_AUDIT_ENABLED("content", "文章审核开关", "boolean", "true",
            "关闭表示发布流程可跳过人工审核（本期仅作配置展示）", false),

    UPLOAD_MAX_SIZE("upload", "上传大小上限(MB)", "number", "10",
            "单文件大小上限，需与容器 multipart 配置保持一致", false),
    UPLOAD_EXTENSIONS("upload", "允许的扩展名", "text", "jpg,jpeg,png,gif,pdf,doc,docx,xls,xlsx,zip",
            "英文逗号分隔，上传时按扩展名白名单校验", false),

    SECURITY_LOGIN_FAIL_LIMIT("security", "登录失败上限", "number", "5",
            "连续失败达到该次数后的账号锁定策略预留项", false),
    SECURITY_SESSION_TIMEOUT("security", "会话超时(分钟)", "number", "30",
            "会话有效期说明，实际超时以容器配置为准", false),
    SECURITY_LOG_RETENTION("security", "日志保留天数", "number", "90",
            "定时任务物理清理超过该天数的操作与登录日志", false),

    MAIL_ENABLED("mail", "邮件通知开关", "boolean", "false",
            "开启后可向审核员发送待审提醒", false),
    MAIL_HOST("mail", "SMTP 主机", "text", "",
            "邮件服务器地址，如 smtp.example.com", false),
    MAIL_USERNAME("mail", "邮箱账号", "text", "",
            "SMTP 登录账号", false),
    MAIL_PASSWORD("mail", "邮箱口令", "password", "",
            "SMTP 登录口令，查询时脱敏显示", true),
    MAIL_FROM("mail", "发件人", "text", "",
            "通知邮件的发件人地址", false);

    private static final Map<String, String> GROUP_LABELS;

    static {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("site", "站点信息");
        labels.put("content", "内容策略");
        labels.put("upload", "上传限制");
        labels.put("security", "安全策略");
        labels.put("mail", "通知设置");
        GROUP_LABELS = Collections.unmodifiableMap(labels);
    }

    private final String group;
    private final String label;
    private final String type;
    private final String defaultValue;
    private final String description;
    private final boolean sensitive;

    ConfigDefinition(String group, String label, String type, String defaultValue,
                     String description, boolean sensitive) {
        this.group = group;
        this.label = label;
        this.type = type;
        this.defaultValue = defaultValue;
        this.description = description;
        this.sensitive = sensitive;
    }

    public String getKey() {
        return name().toLowerCase().replace('_', '.');
    }

    public String getGroup() {
        return group;
    }

    public String getGroupLabel() {
        return GROUP_LABELS.getOrDefault(group, group);
    }

    public String getLabel() {
        return label;
    }

    public String getType() {
        return type;
    }

    public String getDefaultValue() {
        return defaultValue;
    }

    public String getDescription() {
        return description;
    }

    public boolean isSensitive() {
        return sensitive;
    }

    public static Map<String, String> groupLabels() {
        return GROUP_LABELS;
    }

    /** 按配置键查找定义，未知键返回 null。 */
    public static ConfigDefinition of(String key) {
        if (key == null) {
            return null;
        }
        for (ConfigDefinition definition : values()) {
            if (definition.getKey().equals(key)) {
                return definition;
            }
        }
        return null;
    }
}
