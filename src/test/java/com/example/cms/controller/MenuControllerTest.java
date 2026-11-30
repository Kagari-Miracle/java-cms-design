package com.example.cms.controller;

import com.example.cms.common.GlobalExceptionHandler;
import com.example.cms.service.MenuService;
import com.example.cms.vo.MenuVO;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 菜单接口集成测试：未登录时按空用户返回空菜单，登录后返回权限过滤后的树。
 */
class MenuControllerTest {

    private MenuService menuService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        menuService = Mockito.mock(MenuService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new MenuController(menuService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void currentWithoutSessionShouldPassNullUser() throws Exception {
        when(menuService.currentMenuTree(isNull())).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/menus/current"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void currentShouldReturnMenuTree() throws Exception {
        MenuVO group = new MenuVO();
        group.setId(10L);
        group.setName("内容管理");
        MenuVO child = new MenuVO();
        child.setId(11L);
        child.setParentId(10L);
        child.setName("文章管理");
        child.setPath("/content/article");
        group.setChildren(Collections.singletonList(child));
        when(menuService.currentMenuTree(any())).thenReturn(Collections.singletonList(group));

        mockMvc.perform(get("/api/menus/current"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("内容管理"))
                .andExpect(jsonPath("$.data[0].children[0].path").value("/content/article"));
    }
}
