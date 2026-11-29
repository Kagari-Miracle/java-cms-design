package com.example.cms.controller;

import com.example.cms.aspect.LogOperation;
import com.example.cms.aspect.RequirePermission;
import com.example.cms.common.Result;
import com.example.cms.dto.ConfigSaveDTO;
import com.example.cms.service.SystemConfigService;
import com.example.cms.vo.ConfigPageVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 系统配置接口：分组查询与批量保存。
 * 配置持久化在 war 外的属性文件中，保存后立即刷新 LocalCache。
 */
@RestController
@RequestMapping("/api/configs")
public class SystemConfigController {

    private final SystemConfigService systemConfigService;

    public SystemConfigController(SystemConfigService systemConfigService) {
        this.systemConfigService = systemConfigService;
    }

    @GetMapping
    @RequirePermission("config:query")
    public Result<ConfigPageVO> page(@RequestParam(value = "group", required = false) String group) {
        return Result.success(systemConfigService.page(group));
    }

    @PutMapping
    @RequirePermission("config:edit")
    @LogOperation(module = "系统配置", value = "批量保存配置")
    public Result<ConfigPageVO> save(@Valid @RequestBody ConfigSaveDTO dto) {
        return Result.success("配置已保存", systemConfigService.save(dto));
    }
}
