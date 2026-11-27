package com.example.cms.common;

/**
 * 未登录 / 会话失效。
 */
public class UnauthorizedException extends BusinessException {

    public UnauthorizedException(String message) {
        super(ResultCode.UNAUTHORIZED, message);
    }

    public UnauthorizedException() {
        super(ResultCode.UNAUTHORIZED);
    }
}
