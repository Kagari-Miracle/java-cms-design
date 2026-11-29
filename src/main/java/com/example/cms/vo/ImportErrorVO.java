package com.example.cms.vo;

/**
 * 导入错误明细：行号以 Excel 可视行号为准（表头为第 1 行）。
 */
public class ImportErrorVO {

    private int rowNo;
    private String column;
    private String message;

    public ImportErrorVO() {
    }

    public ImportErrorVO(int rowNo, String column, String message) {
        this.rowNo = rowNo;
        this.column = column;
        this.message = message;
    }

    public int getRowNo() {
        return rowNo;
    }

    public void setRowNo(int rowNo) {
        this.rowNo = rowNo;
    }

    public String getColumn() {
        return column;
    }

    public void setColumn(String column) {
        this.column = column;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }
}
