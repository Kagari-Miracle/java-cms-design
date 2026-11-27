package com.example.cms.aspect;

import com.example.cms.common.Result;
import com.example.cms.dto.LoginUser;
import com.example.cms.entity.SysLog;
import com.example.cms.service.SysLogService;
import com.example.cms.util.IpUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

/**
 * 操作日志切面：记录操作人、模块、动作、URI、脱敏参数、IP、耗时与结果码。
 * 日志写入失败不影响主流程。
 */
@Aspect
@Component
@Order(2)
public class RequestLogAspect {

    private static final Logger log = LoggerFactory.getLogger(RequestLogAspect.class);
    private static final int MAX_PARAM_LENGTH = 2000;

    private final SysLogService sysLogService;
    private final ObjectMapper objectMapper;

    public RequestLogAspect(SysLogService sysLogService, ObjectMapper objectMapper) {
        this.sysLogService = sysLogService;
        this.objectMapper = objectMapper;
    }

    @Around("@annotation(logOperation)")
    public Object around(ProceedingJoinPoint joinPoint, LogOperation logOperation) throws Throwable {
        long start = System.currentTimeMillis();
        Integer resultCode = 200;
        String resultMsg = "操作成功";
        try {
            Object result = joinPoint.proceed();
            if (result instanceof Result<?> r) {
                resultCode = r.getCode();
                resultMsg = r.getMessage();
            }
            return result;
        } catch (Throwable ex) {
            resultCode = 500;
            resultMsg = ex.getMessage();
            throw ex;
        } finally {
            record(joinPoint, logOperation, resultCode, resultMsg, (int) (System.currentTimeMillis() - start));
        }
    }

    private void record(ProceedingJoinPoint joinPoint, LogOperation annotation,
                        Integer resultCode, String resultMsg, int duration) {
        try {
            ServletRequestAttributes attributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) {
                return;
            }
            HttpServletRequest request = attributes.getRequest();
            LoginUser loginUser = PermissionAspect.currentUser();

            SysLog sysLog = new SysLog();
            sysLog.setLogType(1);
            if (loginUser != null) {
                sysLog.setUserId(loginUser.getUserId());
                sysLog.setUsername(loginUser.getUsername());
            }
            sysLog.setModule(annotation.module());
            sysLog.setOperation(annotation.value());
            sysLog.setHttpMethod(request.getMethod());
            sysLog.setUri(request.getRequestURI());
            sysLog.setParams(serializeArgs(joinPoint.getArgs()));
            sysLog.setIp(IpUtil.getClientIp(request));
            sysLog.setUserAgent(truncate(request.getHeader("User-Agent"), 500));
            sysLog.setDurationMs(duration);
            sysLog.setResultCode(resultCode);
            sysLog.setResultMsg(truncate(resultMsg, 500));
            sysLog.setCreateTime(LocalDateTime.now());
            sysLogService.recordQuietly(sysLog);
        } catch (Exception ex) {
            log.warn("操作日志记录失败: {}", ex.getMessage());
        }
    }

    private String serializeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "";
        }
        StringBuilder builder = new StringBuilder("[");
        for (Object arg : args) {
            if (arg == null || arg instanceof HttpServletRequest || arg instanceof MultipartFile
                    || arg instanceof jakarta.servlet.http.HttpServletResponse
                    || arg instanceof jakarta.servlet.http.HttpSession) {
                continue;
            }
            if (builder.length() > 1) {
                builder.append(',');
            }
            try {
                builder.append(objectMapper.writeValueAsString(arg));
            } catch (Exception e) {
                builder.append('"').append(String.valueOf(arg)).append('"');
            }
        }
        builder.append(']');
        String json = builder.toString().replaceAll("(\"(?:password|confirmPassword|salt)\"\\s*:\\s*)\"[^\"]*\"", "$1\"***\"");
        return truncate(json, MAX_PARAM_LENGTH);
    }

    private String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
