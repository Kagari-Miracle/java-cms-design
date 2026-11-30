package com.example.cms.controller;

import com.example.cms.common.GlobalExceptionHandler;
import com.example.cms.entity.SysPermission;
import com.example.cms.service.PermissionService;
import com.example.cms.vo.MenuVO;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Arrays;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 权限接口集成测试：平铺列表、权限树、表单校验与删除。
 */
class PermissionControllerTest {

    private PermissionService permissionService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        permissionService = Mockito.mock(PermissionService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new PermissionController(permissionService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    private SysPermission permission(Long id, String code, String name, int type) {
        SysPermission permission = new SysPermission();
        permission.setId(id);
        permission.setPermCode(code);
        permission.setPermName(name);
        permission.setPermType(type);
        return permission;
    }

    @Test
    void listShouldReturnFlatPermissions() throws Exception {
        when(permissionService.listAll()).thenReturn(Arrays.asList(
                permission(1L, "dashboard", "仪表盘", 2),
                permission(2L, "dashboard:view", "查看仪表盘", 3)));

        mockMvc.perform(get("/api/permissions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[1].permCode").value("dashboard:view"))
                .andExpect(jsonPath("$.data[1].permType").value(3));
    }

    @Test
    void treeShouldReturnNestedNodes() throws Exception {
        MenuVO parent = new MenuVO();
        parent.setId(10L);
        parent.setName("内容管理");
        MenuVO child = new MenuVO();
        child.setId(11L);
        child.setParentId(10L);
        child.setName("文章管理");
        parent.setChildren(Collections.singletonList(child));
        when(permissionService.tree()).thenReturn(Collections.singletonList(parent));

        mockMvc.perform(get("/api/permissions/tree"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].name").value("内容管理"))
                .andExpect(jsonPath("$.data[0].children[0].name").value("文章管理"));
    }

    @Test
    void detailShouldReturnPermission() throws Exception {
        when(permissionService.detail(2L)).thenReturn(permission(2L, "dashboard:view", "查看仪表盘", 3));

        mockMvc.perform(get("/api/permissions/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permCode").value("dashboard:view"));
    }

    @Test
    void createShouldRejectInvalidPermCode() throws Exception {
        mockMvc.perform(post("/api/permissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permCode\":\"1bad code\",\"permName\":\"非法权限\",\"permType\":3}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("权限标识格式不正确"));
    }

    @Test
    void createShouldRejectMissingPermName() throws Exception {
        mockMvc.perform(post("/api/permissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permCode\":\"article:export\",\"permType\":3}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("权限名称不能为空"));
    }

    @Test
    void createShouldRejectPermTypeOutOfRange() throws Exception {
        mockMvc.perform(post("/api/permissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permCode\":\"article:export\",\"permName\":\"导出\",\"permType\":4}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("权限类型只能为 1/2/3"));
    }

    @Test
    void createShouldDelegateAndReturnId() throws Exception {
        when(permissionService.create(any())).thenReturn(300L);

        mockMvc.perform(post("/api/permissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parentId\":10,\"permCode\":\"article:export\",\"permName\":\"导出文章\",\"permType\":3,\"path\":\"/api/excel/articles/export\",\"httpMethod\":\"GET\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("新增成功"))
                .andExpect(jsonPath("$.data").value(300));
    }

    @Test
    void updateShouldDelegate() throws Exception {
        mockMvc.perform(put("/api/permissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":100,\"parentId\":11,\"permCode\":\"article:query\",\"permName\":\"查询文章\",\"permType\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(permissionService).update(any());
    }

    @Test
    void deleteShouldDelegate() throws Exception {
        mockMvc.perform(delete("/api/permissions/300"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(permissionService).delete(eq(300L));
    }
}
