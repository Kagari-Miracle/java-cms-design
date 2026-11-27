package com.example.cms.common;

/**
 * 业务异常：携带结果码，由全局异常处理器转换为统一响应。
 */
public class BusinessException extends RuntimeException {

    private final ResultCode resultCode;

    public BusinessException(ResultCode resultCode, String message) {
        super(message);
        this.resultCode = resultCode;
    }

    public BusinessException(ResultCode resultCode) {
        this(resultCode, resultCode.getMessage());
    }

    public ResultCode getResultCode() {
        return resultCode;
    }
}
