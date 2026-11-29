package com.example.cms.controller;

import com.example.cms.aspect.LogOperation;
import com.example.cms.aspect.RequirePermission;
import com.example.cms.cache.CmsCacheManager;
import com.example.cms.common.Result;
import com.example.cms.vo.CacheStatsVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 本地缓存运维接口：查看各命名空间命中情况、手动清理缓存。
 * 仅超级管理员（cache:clear）可操作，避免普通编辑误清导致回源压力。
 */
@RestController
@RequestMapping("/api/cache")
public class CacheController {

    private final CmsCacheManager cacheManager;

    public CacheController(CmsCacheManager cacheManager) {
        this.cacheManager = cacheManager;
    }

    @GetMapping("/stats")
    @RequirePermission("cache:clear")
    public Result<List<CacheStatsVO>> stats() {
        return Result.success(cacheManager.stats());
    }

    @PostMapping("/clear")
    @RequirePermission("cache:clear")
    @LogOperation(module = "缓存管理", value = "清理全部缓存")
    public Result<Void> clear() {
        cacheManager.clearAll();
        return Result.success("缓存已清理", null);
    }
}
