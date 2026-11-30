package com.example.cms.controller;

import com.example.cms.common.GlobalExceptionHandler;
import com.example.cms.service.SystemConfigService;
import com.example.cms.vo.ConfigGroupVO;
import com.example.cms.vo.ConfigItemVO;
import com.example.cms.vo.ConfigPageVO;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Arrays;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 系统配置接口集成测试：分组查询、批量保存与嵌套校验。
 */
class SystemConfigControllerTest {

    private SystemConfigService systemConfigService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        systemConfigService = Mockito.mock(SystemConfigService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new SystemConfigController(systemConfigService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void pageShouldReturnGroupedConfigs() throws Exception {
        ConfigItemVO item = new ConfigItemVO();
        item.setKey("site.name");
        item.setLabel("站点名称");
        item.setValue("CMS 内容管理系统");
        ConfigGroupVO group = new ConfigGroupVO();
        group.setGroup("site");
        group.setGroupLabel("站点信息");
        group.setItems(Arrays.asList(item));
        ConfigPageVO page = new ConfigPageVO();
        page.setFilePath("D:/cms/config/cms.properties");
        page.setGroups(Arrays.asList(group));
        when(systemConfigService.page("site")).thenReturn(page);

        mockMvc.perform(get("/api/configs").param("group", "site"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.filePath").value("D:/cms/config/cms.properties"))
                .andExpect(jsonPath("$.data.groups[0].groupLabel").value("站点信息"))
                .andExpect(jsonPath("$.data.groups[0].items[0].key").value("site.name"))
                .andExpect(jsonPath("$.data.groups[0].items[0].value").value("CMS 内容管理系统"));
    }

    @Test
    void saveShouldReturnRefreshedPage() throws Exception {
        ConfigPageVO page = new ConfigPageVO();
        when(systemConfigService.save(any())).thenReturn(page);

        mockMvc.perform(put("/api/configs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"key\":\"site.name\",\"value\":\"CMS\"},{\"key\":\"site.icp\",\"value\":\"京ICP备00000000号\"}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("配置已保存"))
                .andExpect(jsonPath("$.data").exists());
        verify(systemConfigService).save(any());
    }

    @Test
    void saveShouldRejectEmptyItems() throws Exception {
        mockMvc.perform(put("/api/configs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message").value("请至少提交一项配置"));
    }

    @Test
    void saveShouldRejectBlankKey() throws Exception {
        mockMvc.perform(put("/api/configs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"key\":\" \",\"value\":\"x\"}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("配置键不能为空"));
    }

    @Test
    void pageShouldPassGroupFilter() throws Exception {
        when(systemConfigService.page(null)).thenReturn(new ConfigPageVO());

        mockMvc.perform(get("/api/configs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.groups").isEmpty());
        verify(systemConfigService).page(eq(null));
    }
}
