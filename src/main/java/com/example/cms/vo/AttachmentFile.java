package com.example.cms.vo;

import java.nio.file.Path;

/**
 * 附件下载信息：原始文件名、MIME 类型、大小与磁盘路径。
 * 由 Controller 组装成流式响应，避免在 Service 层依赖 HTTP 对象。
 */
public class AttachmentFile {

    private final String originalName;

    private final String contentType;

    private final long size;

    private final Path path;

    public AttachmentFile(String originalName, String contentType, long size, Path path) {
        this.originalName = originalName;
        this.contentType = contentType;
        this.size = size;
        this.path = path;
    }

    public String getOriginalName() {
        return originalName;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSize() {
        return size;
    }

    public Path getPath() {
        return path;
    }
}
