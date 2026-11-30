package com.example.cms.controller;

import com.example.cms.common.GlobalExceptionHandler;
import com.example.cms.entity.SysRole;
import com.example.cms.service.RoleService;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Arrays;
import java.util.List;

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
 * 角色接口集成测试：列表、选项、表单校验与权限分配。
 */
class RoleControllerTest {

    private RoleService roleService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        roleService = Mockito.mock(RoleService.class);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setMessageInterpolator(new ParameterMessageInterpolator());
        validator.afterPropertiesSet();

        mockMvc = MockMvcBuilders.standaloneSetup(new RoleController(roleService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void listShouldReturnRoles() throws Exception {
        SysRole role = new SysRole();
        role.setId(1L);
        role.setRoleCode("SUPER_ADMIN");
        role.setRoleName("超级管理员");
        when(roleService.listEnabled()).thenReturn(Arrays.asList(role));

        mockMvc.perform(get("/api/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].roleCode").value("SUPER_ADMIN"))
                .andExpect(jsonPath("$.data[0].roleName").value("超级管理员"));
    }

    @Test
    void optionsShouldReturnEnabledRoles() throws Exception {
        SysRole role = new SysRole();
        role.setId(2L);
        role.setRoleCode("CONTENT_EDITOR");
        when(roleService.listEnabled()).thenReturn(Arrays.asList(role));

        mockMvc.perform(get("/api/roles/options"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(2))
                .andExpect(jsonPath("$.data[0].roleCode").value("CONTENT_EDITOR"));
    }

    @Test
    void createShouldValidateRoleCodeFormat() throws Exception {
        mockMvc.perform(post("/api/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleCode\":\"auditor\",\"roleName\":\"审核员\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("角色编码需为大写字母、数字、下划线，长度 2-50"));
    }

    @Test
    void createShouldRejectBlankRoleName() throws Exception {
        mockMvc.perform(post("/api/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleCode\":\"AUDITOR\",\"roleName\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("角色名称不能为空"));
    }

    @Test
    void createShouldDelegateAndReturnId() throws Exception {
        when(roleService.create(any())).thenReturn(5L);

        mockMvc.perform(post("/api/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roleCode\":\"AUDITOR\",\"roleName\":\"审核员\",\"sort\":2,\"status\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("新增成功"))
                .andExpect(jsonPath("$.data").value(5));
    }

    @Test
    void updateShouldDelegate() throws Exception {
        mockMvc.perform(put("/api/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"id\":3,\"roleCode\":\"AUDITOR\",\"roleName\":\"审核员\",\"sort\":2,\"status\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(roleService).update(any());
    }

    @Test
    void deleteShouldDelegate() throws Exception {
        mockMvc.perform(delete("/api/roles/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(roleService).delete(eq(3L));
    }

    @Test
    void permissionIdsShouldReturnList() throws Exception {
        when(roleService.permissionIds(2L)).thenReturn(Arrays.asList(1L, 2L, 100L));

        mockMvc.perform(get("/api/roles/2/permissions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[2]").value(100));
    }

    @Test
    void assignPermissionsShouldRequireList() throws Exception {
        mockMvc.perform(put("/api/roles/2/permissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("权限列表不能为空"));
    }

    @Test
    void assignPermissionsShouldDelegate() throws Exception {
        mockMvc.perform(put("/api/roles/2/permissions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"permissionIds\":[1,2,100]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));
        verify(roleService).assignPermissions(2L, List.of(1L, 2L, 100L));
    }
}
