package com.example.cms.controller;

import com.example.cms.common.GlobalExceptionHandler;
import com.example.cms.service.JobTaskService;
import com.example.cms.vo.JobStatusVO;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Arrays;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 定时任务接口集成测试：列表、启停与手动执行。
 */
class JobControllerTest {

    private JobTaskService jobTaskService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        jobTaskService = Mockito.mock(JobTaskService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new JobController(jobTaskService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void listShouldReturnJobStatus() throws Exception {
        JobStatusVO warmup = new JobStatusVO();
        warmup.setId(JobTaskService.DASHBOARD_WARMUP);
        warmup.setName("看板缓存预热");
        warmup.setEnabled(true);
        warmup.setSchedule("0 */5 * * * ?");
        JobStatusVO cleanup = new JobStatusVO();
        cleanup.setId(JobTaskService.LOG_CLEANUP);
        cleanup.setName("历史日志清理");
        cleanup.setEnabled(false);
        when(jobTaskService.list()).thenReturn(Arrays.asList(warmup, cleanup));

        mockMvc.perform(get("/api/jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value("dashboardCacheWarmup"))
                .andExpect(jsonPath("$.data[0].enabled").value(true))
                .andExpect(jsonPath("$.data[1].enabled").value(false));
    }

    @Test
    void toggleShouldRequireEnabledFlag() throws Exception {
        mockMvc.perform(put("/api/jobs/logCleanup/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("请指定启用或停用"));
    }

    @Test
    void toggleShouldDelegate() throws Exception {
        JobStatusVO status = new JobStatusVO();
        status.setId(JobTaskService.LOG_CLEANUP);
        status.setEnabled(false);
        when(jobTaskService.toggle(JobTaskService.LOG_CLEANUP, false)).thenReturn(status);

        mockMvc.perform(put("/api/jobs/logCleanup/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("任务状态已更新"))
                .andExpect(jsonPath("$.data.enabled").value(false));
        verify(jobTaskService).toggle(JobTaskService.LOG_CLEANUP, false);
    }

    @Test
    void runShouldDelegate() throws Exception {
        JobStatusVO status = new JobStatusVO();
        status.setId(JobTaskService.PENDING_SCAN);
        status.setLastResult("SUCCESS");
        when(jobTaskService.run(JobTaskService.PENDING_SCAN)).thenReturn(status);

        mockMvc.perform(post("/api/jobs/pendingArticleScan/run"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("任务已执行"))
                .andExpect(jsonPath("$.data.lastResult").value("SUCCESS"));
    }
}
