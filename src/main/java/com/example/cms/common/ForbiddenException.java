package com.example.cms.common;

/**
 * 已登录但缺少接口所需权限。
 */
public class ForbiddenException extends BusinessException {

    public ForbiddenException(String message) {
        super(ResultCode.FORBIDDEN, message);
    }

    public ForbiddenException() {
        super(ResultCode.FORBIDDEN);
    }
}
