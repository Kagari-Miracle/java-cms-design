package com.example.cms.vo;

import java.util.ArrayList;
import java.util.List;

/**
 * 导入结果。采用整批事务策略：只要存在校验错误，全部行都不入库，
 * 前端按行号与列名展示错误，用户修正后重新导入。
 */
public class ImportResultVO {

    private int total;
    private int successCount;
    private int failCount;
    private String message;
    private List<ImportErrorVO> errors = new ArrayList<>();

    public int getTotal() {
        return total;
    }

    public void setTotal(int total) {
        this.total = total;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(int successCount) {
        this.successCount = successCount;
    }

    public int getFailCount() {
        return failCount;
    }

    public void setFailCount(int failCount) {
        this.failCount = failCount;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public List<ImportErrorVO> getErrors() {
        return errors;
    }

    public void setErrors(List<ImportErrorVO> errors) {
        this.errors = errors == null ? new ArrayList<>() : errors;
    }
}
