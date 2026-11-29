package com.example.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.cms.common.ArticleStatus;
import com.example.cms.common.BusinessException;
import com.example.cms.common.ResultCode;
import com.example.cms.entity.SysArticle;
import com.example.cms.entity.SysLog;
import com.example.cms.mapper.SysArticleMapper;
import com.example.cms.mapper.SysLogMapper;
import com.example.cms.service.CategoryService;
import com.example.cms.service.DashboardService;
import com.example.cms.service.JobTaskService;
import com.example.cms.service.SysLogService;
import com.example.cms.service.SystemConfigService;
import com.example.cms.vo.JobStatusVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/**
 * 内存定时任务注册表。
 * <p>
 * 任务定义写在代码里，运行状态（启停、最近执行、成功/失败次数）保存在内存中，
 * 不新增任务表。容器重启后全部任务恢复默认启用，执行统计归零。
 */
@Service
public class JobTaskServiceImpl implements JobTaskService {

    private static final Logger log = LoggerFactory.getLogger(JobTaskServiceImpl.class);
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final int LOG_DELETE_BATCH = 2000;
    private static final int LOG_DELETE_MAX_PER_RUN = 20000;
    private static final int PENDING_HOURS = 24;

    private final Map<String, JobState> states = new LinkedHashMap<>();

    private final DashboardService dashboardService;
    private final CategoryService categoryService;
    private final SysArticleMapper articleMapper;
    private final SysLogMapper logMapper;
    private final SysLogService sysLogService;
    private final SystemConfigService configService;

    public JobTaskServiceImpl(DashboardService dashboardService,
                              CategoryService categoryService,
                              SysArticleMapper articleMapper,
                              SysLogMapper logMapper,
                              SysLogService sysLogService,
                              SystemConfigService configService) {
        this.dashboardService = dashboardService;
        this.categoryService = categoryService;
        this.articleMapper = articleMapper;
        this.logMapper = logMapper;
        this.sysLogService = sysLogService;
        this.configService = configService;

        register(new JobState(DASHBOARD_WARMUP, "看板缓存预热",
                "刷新分类树与看板概览缓存，降低首屏请求的回源压力", "每 5 分钟",
                this::warmDashboardCache));
        register(new JobState(LOG_CLEANUP, "历史日志清理",
                "物理删除超过保留天数的操作与登录日志，单次最多 2 万条", "每天 03:30",
                this::cleanExpiredLogs));
        register(new JobState(PENDING_SCAN, "待审核超时扫描",
                "统计创建超过 24 小时仍未审核的文章并写入操作日志", "每 30 分钟",
                this::scanPendingArticles));
    }

    @Override
    public List<JobStatusVO> list() {
        List<JobStatusVO> list = new ArrayList<>();
        for (JobState state : states.values()) {
            list.add(toVO(state));
        }
        return list;
    }

    @Override
    public JobStatusVO toggle(String jobId, boolean enabled) {
        JobState state = require(jobId);
        state.enabled = enabled;
        return toVO(state);
    }

    @Override
    public JobStatusVO run(String jobId) {
        JobState state = require(jobId);
        execute(state, true);
        return toVO(state);
    }

    @Override
    public void executeIfEnabled(String jobId) {
        JobState state = require(jobId);
        if (!state.enabled) {
            return;
        }
        execute(state, false);
    }

    /**
     * @param manual 手动触发时若任务正在运行则报错；定时触发时静默跳过，避免堆积
     */
    private void execute(JobState state, boolean manual) {
        if (!state.running.compareAndSet(false, true)) {
            if (manual) {
                throw new BusinessException(ResultCode.CONFLICT, "任务正在执行中，请稍后再试");
            }
            return;
        }
        LocalDateTime start = LocalDateTime.now();
        state.lastStart = start;
        state.lastMessage = "执行中…";
        try {
            String message = state.action.get();
            state.lastResult = "SUCCESS";
            state.lastMessage = truncate(message);
            state.runCount++;
        } catch (Exception ex) {
            state.lastResult = "FAILED";
            state.lastMessage = truncate("执行失败：" + ex.getMessage());
            state.failCount++;
            log.warn("定时任务执行失败：{}", state.name, ex);
        } finally {
            state.lastEnd = LocalDateTime.now();
            state.lastDurationMs = java.time.Duration.between(start, state.lastEnd).toMillis();
            state.running.set(false);
        }
    }

    private String warmDashboardCache() {
        categoryService.tree(null);
        dashboardService.all(30, 10);
        return "分类树与看板缓存已预热";
    }

    private String cleanExpiredLogs() {
        int retentionDays = configService.getInt("security.log.retention", 90);
        LocalDateTime before = LocalDateTime.now().minusDays(Math.max(1, retentionDays));
        int total = 0;
        int rows;
        do {
            rows = logMapper.deleteBefore(before, LOG_DELETE_BATCH);
            total += Math.max(0, rows);
        } while (rows == LOG_DELETE_BATCH && total < LOG_DELETE_MAX_PER_RUN);
        return "清理 " + total + " 条 " + retentionDays + " 天前日志";
    }

    private String scanPendingArticles() {
        LocalDateTime deadline = LocalDateTime.now().minusHours(PENDING_HOURS);
        Long count = articleMapper.selectCount(new LambdaQueryWrapper<SysArticle>()
                .eq(SysArticle::getStatus, ArticleStatus.PENDING.getCode())
                .lt(SysArticle::getCreateTime, deadline));
        long pending = count == null ? 0L : count;
        if (pending > 0) {
            SysLog sysLog = new SysLog();
            sysLog.setLogType(1);
            sysLog.setUsername("system");
            sysLog.setModule("定时任务");
            sysLog.setOperation("待审核超时扫描");
            sysLog.setUri("/system/job");
            sysLog.setIp("127.0.0.1");
            sysLog.setDurationMs(0);
            sysLog.setResultCode(200);
            sysLog.setResultMsg("待审核超 " + PENDING_HOURS + " 小时文章 " + pending + " 篇");
            sysLog.setCreateTime(LocalDateTime.now());
            sysLogService.recordQuietly(sysLog);
        }
        return "待审核超 " + PENDING_HOURS + " 小时文章 " + pending + " 篇";
    }

    private void register(JobState state) {
        states.put(state.id, state);
    }

    private JobState require(String jobId) {
        JobState state = states.get(jobId);
        if (state == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "定时任务不存在：" + jobId);
        }
        return state;
    }

    private JobStatusVO toVO(JobState state) {
        JobStatusVO vo = new JobStatusVO();
        vo.setId(state.id);
        vo.setName(state.name);
        vo.setDescription(state.description);
        vo.setSchedule(state.schedule);
        vo.setEnabled(state.enabled);
        vo.setRunning(state.running.get());
        vo.setLastStartTime(format(state.lastStart));
        vo.setLastEndTime(format(state.lastEnd));
        vo.setLastDurationMs(state.lastDurationMs);
        vo.setLastResult(state.lastResult);
        vo.setLastResultText(resultText(state.lastResult));
        vo.setLastMessage(state.lastMessage);
        vo.setRunCount(state.runCount);
        vo.setFailCount(state.failCount);
        return vo;
    }

    private String format(LocalDateTime time) {
        return time == null ? "" : time.format(DATE_TIME);
    }

    private String resultText(String result) {
        return switch (result) {
            case "SUCCESS" -> "成功";
            case "FAILED" -> "失败";
            default -> "未执行";
        };
    }

    private String truncate(String message) {
        if (message == null) {
            return "";
        }
        return message.length() > 300 ? message.substring(0, 300) + "…" : message;
    }

    /** 单个任务的元数据与运行状态。 */
    private static final class JobState {
        private final String id;
        private final String name;
        private final String description;
        private final String schedule;
        private final Supplier<String> action;

        private volatile boolean enabled = true;
        private final AtomicBoolean running = new AtomicBoolean(false);
        private volatile LocalDateTime lastStart;
        private volatile LocalDateTime lastEnd;
        private volatile long lastDurationMs;
        private volatile String lastResult = "NEVER";
        private volatile String lastMessage = "尚未执行";
        private volatile long runCount;
        private volatile long failCount;

        private JobState(String id, String name, String description, String schedule,
                         Supplier<String> action) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.schedule = schedule;
            this.action = action;
        }
    }
}
