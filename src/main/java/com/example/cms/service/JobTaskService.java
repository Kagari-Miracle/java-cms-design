package com.example.cms.service;

import com.example.cms.vo.JobStatusVO;

import java.util.List;

/**
 * 定时任务注册表服务。
 * 任务本身由 Spring {@code @Scheduled} 触发，是否真正执行由本注册表的 enabled 标记决定；
 * 管理页可查看最近执行结果、启停任务，并手动触发一次。
 */
public interface JobTaskService {

    String DASHBOARD_WARMUP = "dashboardCacheWarmup";
    String LOG_CLEANUP = "logCleanup";
    String PENDING_SCAN = "pendingArticleScan";

    List<JobStatusVO> list();

    JobStatusVO toggle(String jobId, boolean enabled);

    /** 手动执行一次，不受 enabled 限制。 */
    JobStatusVO run(String jobId);

    /** @Scheduled 入口调用：未启用时直接跳过。 */
    void executeIfEnabled(String jobId);
}
