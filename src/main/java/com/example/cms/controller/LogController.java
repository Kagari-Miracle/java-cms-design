package com.example.cms.controller;

import com.example.cms.aspect.RequirePermission;
import com.example.cms.common.PageResult;
import com.example.cms.common.Result;
import com.example.cms.dto.LogQueryDTO;
import com.example.cms.entity.SysLog;
import com.example.cms.service.SysLogService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 日志查询接口。
 */
@RestController
@RequestMapping("/api/logs")
public class LogController {

    private final SysLogService sysLogService;

    public LogController(SysLogService sysLogService) {
        this.sysLogService = sysLogService;
    }

    @GetMapping("/operation")
    @RequirePermission("log:operation:query")
    public Result<PageResult<SysLog>> operation(LogQueryDTO query) {
        query.setLogType(1);
        return Result.success(sysLogService.page(query));
    }

    @GetMapping("/login")
    @RequirePermission("log:login:query")
    public Result<PageResult<SysLog>> login(LogQueryDTO query) {
        query.setLogType(2);
        return Result.success(sysLogService.page(query));
    }
}
