package com.example.cms.controller;

import com.example.cms.common.GlobalExceptionHandler;
import com.example.cms.common.PageResult;
import com.example.cms.dto.LogQueryDTO;
import com.example.cms.entity.SysLog;
import com.example.cms.service.SysLogService;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 日志接口集成测试：操作日志固定 logType=1，登录日志固定 logType=2。
 */
class LogControllerTest {

    private SysLogService sysLogService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        sysLogService = Mockito.mock(SysLogService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new LogController(sysLogService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void operationShouldForceLogTypeOne() throws Exception {
        SysLog log = new SysLog();
        log.setId(1L);
        log.setModule("文章管理");
        log.setOperation("新增文章");
        log.setResultCode(200);
        when(sysLogService.page(any())).thenReturn(
                new PageResult<>(1L, 1L, 10L, Collections.singletonList(log)));

        mockMvc.perform(get("/api/logs/operation")
                        .param("keyword", "文章")
                        .param("pageNum", "1")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].module").value("文章管理"))
                .andExpect(jsonPath("$.data.records[0].resultCode").value(200));

        ArgumentCaptor<LogQueryDTO> captor = ArgumentCaptor.forClass(LogQueryDTO.class);
        verify(sysLogService).page(captor.capture());
        assertEquals(1, captor.getValue().getLogType());
        assertEquals("文章", captor.getValue().getKeyword());
    }

    @Test
    void loginShouldForceLogTypeTwo() throws Exception {
        when(sysLogService.page(any())).thenReturn(PageResult.empty(1L, 10L));

        mockMvc.perform(get("/api/logs/login").param("keyword", "admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0))
                .andExpect(jsonPath("$.data.records").isEmpty());

        ArgumentCaptor<LogQueryDTO> captor = ArgumentCaptor.forClass(LogQueryDTO.class);
        verify(sysLogService).page(captor.capture());
        assertEquals(2, captor.getValue().getLogType());
    }
}
