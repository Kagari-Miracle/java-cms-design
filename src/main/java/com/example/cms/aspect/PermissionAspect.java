package com.example.cms.aspect;

import com.example.cms.common.ForbiddenException;
import com.example.cms.common.UnauthorizedException;
import com.example.cms.dto.LoginUser;
import jakarta.servlet.http.HttpSession;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * 基于 Spring AOP 的接口权限校验。
 * 未登录返回 401，已登录但缺少权限返回 403。
 */
@Aspect
@Component
@Order(1)
public class PermissionAspect {

    public static final String SESSION_KEY = "loginUser";

    @Around("@annotation(requirePermission)")
    public Object around(ProceedingJoinPoint joinPoint, RequirePermission requirePermission) throws Throwable {
        LoginUser loginUser = currentUser();
        if (loginUser == null) {
            throw new UnauthorizedException();
        }
        if (!loginUser.hasPermission(requirePermission.value())) {
            throw new ForbiddenException("缺少权限：" + requirePermission.value());
        }
        return joinPoint.proceed();
    }

    /** 从当前请求会话中取登录用户；无请求上下文时返回 null。 */
    public static LoginUser currentUser() {
        ServletRequestAttributes attributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attributes == null) {
            return null;
        }
        HttpSession session = attributes.getRequest().getSession(false);
        if (session == null) {
            return null;
        }
        Object value = session.getAttribute(SESSION_KEY);
        return value instanceof LoginUser ? (LoginUser) value : null;
    }
}
