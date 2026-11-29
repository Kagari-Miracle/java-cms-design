package com.example.cms.task;

import com.example.cms.service.JobTaskService;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Spring 定时任务入口。
 * <p>
 * 这里只负责按周期触发，具体任务逻辑与启停判断交给内存注册表，
 * 因此管理页停用任务后无需重启容器。
 */
@Component
public class ScheduledJobTasks {

    private final JobTaskService jobTaskService;

    public ScheduledJobTasks(JobTaskService jobTaskService) {
        this.jobTaskService = jobTaskService;
    }

    /** 启动 1 分钟后首次执行，之后每 5 分钟预热看板缓存。 */
    @Scheduled(fixedRate = 300_000L, initialDelay = 60_000L)
    public void dashboardCacheWarmup() {
        jobTaskService.executeIfEnabled(JobTaskService.DASHBOARD_WARMUP);
    }

    /** 每天凌晨 03:30 清理超过保留天数的历史日志。 */
    @Scheduled(cron = "0 30 3 * * ?", zone = "Asia/Shanghai")
    public void logCleanup() {
        jobTaskService.executeIfEnabled(JobTaskService.LOG_CLEANUP);
    }

    /** 启动 2 分钟后首次执行，之后每 30 分钟扫描一次待审核超时文章。 */
    @Scheduled(fixedRate = 1_800_000L, initialDelay = 120_000L)
    public void pendingArticleScan() {
        jobTaskService.executeIfEnabled(JobTaskService.PENDING_SCAN);
    }
}
