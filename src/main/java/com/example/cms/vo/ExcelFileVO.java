package com.example.cms.vo;

/**
 * 导出文件载体：服务层生成字节数组，Controller 负责设置下载响应头。
 */
public class ExcelFileVO {

    private String fileName;
    private byte[] content;
    private String contentType =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public byte[] getContent() {
        return content;
    }

    public void setContent(byte[] content) {
        this.content = content;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }
}
