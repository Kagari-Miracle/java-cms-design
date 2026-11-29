package com.example.cms.service;

import com.example.cms.common.BusinessException;
import com.example.cms.mapper.SysArticleMapper;
import com.example.cms.mapper.SysLogMapper;
import com.example.cms.service.impl.JobTaskServiceImpl;
import com.example.cms.vo.JobStatusVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JobTaskServiceImplTest {

    private DashboardService dashboardService;
    private CategoryService categoryService;
    private SysArticleMapper articleMapper;
    private SysLogMapper logMapper;
    private SysLogService sysLogService;
    private SystemConfigService configService;
    private JobTaskServiceImpl jobService;

    @BeforeEach
    void setUp() {
        dashboardService = Mockito.mock(DashboardService.class);
        categoryService = Mockito.mock(CategoryService.class);
        articleMapper = Mockito.mock(SysArticleMapper.class);
        logMapper = Mockito.mock(SysLogMapper.class);
        sysLogService = Mockito.mock(SysLogService.class);
        configService = Mockito.mock(SystemConfigService.class);
        jobService = new JobTaskServiceImpl(dashboardService, categoryService, articleMapper,
                logMapper, sysLogService, configService);
    }

    @Test
    void registryShouldExposeThreeBuiltInJobs() {
        List<JobStatusVO> jobs = jobService.list();
        assertEquals(3, jobs.size());
        assertEquals(JobTaskService.DASHBOARD_WARMUP, jobs.get(0).getId());
        assertEquals("未执行", jobs.get(0).getLastResultText());
        assertTrue(jobs.get(0).isEnabled());
    }

    @Test
    void disabledJobShouldNotRunFromScheduler() {
        jobService.toggle(JobTaskService.DASHBOARD_WARMUP, false);
        jobService.executeIfEnabled(JobTaskService.DASHBOARD_WARMUP);

        verify(categoryService, never()).tree(any());
        verify(dashboardService, never()).all(anyInt(), anyInt());
    }

    @Test
    void manualRunShouldWorkEvenWhenDisabled() {
        jobService.toggle(JobTaskService.DASHBOARD_WARMUP, false);
        JobStatusVO status = jobService.run(JobTaskService.DASHBOARD_WARMUP);

        verify(categoryService).tree(null);
        verify(dashboardService).all(30, 10);
        assertFalse(status.isEnabled());
        assertEquals("SUCCESS", status.getLastResult());
        assertEquals(1, status.getRunCount());
        assertTrue(status.getLastMessage().contains("预热"));
    }

    @Test
    void failureShouldBeRecordedWithoutBreakingCaller() {
        when(dashboardService.all(anyInt(), anyInt())).thenThrow(new IllegalStateException("数据库连接失败"));

        JobStatusVO status = jobService.run(JobTaskService.DASHBOARD_WARMUP);

        assertEquals("FAILED", status.getLastResult());
        assertEquals(1, status.getFailCount());
        assertTrue(status.getLastMessage().contains("数据库连接失败"));
    }

    @Test
    void logCleanupShouldUseConfiguredRetention() {
        when(configService.getInt("security.log.retention", 90)).thenReturn(30);
        when(logMapper.deleteBefore(any(), anyInt())).thenReturn(0);

        JobStatusVO status = jobService.run(JobTaskService.LOG_CLEANUP);
        assertEquals("SUCCESS", status.getLastResult());
        assertTrue(status.getLastMessage().contains("30 天前"));
    }

    @Test
    void pendingScanShouldWriteLogWhenOverdueArticlesExist() {
        when(articleMapper.selectCount(any())).thenReturn(2L);

        JobStatusVO status = jobService.run(JobTaskService.PENDING_SCAN);
        assertEquals("SUCCESS", status.getLastResult());
        assertTrue(status.getLastMessage().contains("2 篇"));
        verify(sysLogService).recordQuietly(any());
    }

    @Test
    void unknownJobShouldBeRejected() {
        assertThrows(BusinessException.class, () -> jobService.run("notExists"));
        assertThrows(BusinessException.class, () -> jobService.toggle("notExists", true));
    }
}
