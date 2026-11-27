package com.example.cms.service;

import com.example.cms.aspect.PermissionAspect;
import com.example.cms.common.BusinessException;
import com.example.cms.common.ForbiddenException;
import com.example.cms.common.UnauthorizedException;
import com.example.cms.dto.LoginDTO;
import com.example.cms.dto.LoginUser;
import com.example.cms.dto.RegisterDTO;
import com.example.cms.entity.SysPermission;
import com.example.cms.entity.SysRole;
import com.example.cms.entity.SysUser;
import com.example.cms.entity.SysUserRole;
import com.example.cms.mapper.SysPermissionMapper;
import com.example.cms.mapper.SysRoleMapper;
import com.example.cms.mapper.SysUserMapper;
import com.example.cms.mapper.SysUserRoleMapper;
import com.example.cms.service.impl.AuthServiceImpl;
import com.example.cms.util.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuthServiceImplTest {

    private SysUserMapper userMapper;
    private SysRoleMapper roleMapper;
    private SysPermissionMapper permissionMapper;
    private SysUserRoleMapper userRoleMapper;
    private SysLogService sysLogService;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        userMapper = Mockito.mock(SysUserMapper.class);
        roleMapper = Mockito.mock(SysRoleMapper.class);
        permissionMapper = Mockito.mock(SysPermissionMapper.class);
        userRoleMapper = Mockito.mock(SysUserRoleMapper.class);
        sysLogService = Mockito.mock(SysLogService.class);
        authService = new AuthServiceImpl(userMapper, roleMapper, permissionMapper, userRoleMapper, sysLogService);
    }

    @Test
    void registerShouldHashPasswordAndAssignDefaultRole() {
        when(userMapper.selectByUsername("newuser")).thenReturn(null);
        SysRole viewer = new SysRole();
        viewer.setId(4L);
        viewer.setRoleCode("VIEWER");
        when(roleMapper.selectOne(any())).thenReturn(viewer);
        when(userMapper.insert(any(SysUser.class))).thenAnswer(invocation -> {
            invocation.getArgument(0, SysUser.class).setId(10L);
            return 1;
        });

        RegisterDTO dto = registerDto("newuser", "New@2026", "New@2026");
        authService.register(dto);

        org.mockito.ArgumentCaptor<SysUser> userCaptor = org.mockito.ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).insert(userCaptor.capture());
        org.junit.jupiter.api.Assertions.assertEquals("newuser", userCaptor.getValue().getUsername());
        org.junit.jupiter.api.Assertions.assertEquals(64, userCaptor.getValue().getPassword().length());
        org.junit.jupiter.api.Assertions.assertEquals(16, userCaptor.getValue().getSalt().length());

        org.mockito.ArgumentCaptor<SysUserRole> relationCaptor =
                org.mockito.ArgumentCaptor.forClass(SysUserRole.class);
        verify(userRoleMapper).insert(relationCaptor.capture());
        assertEquals(10L, relationCaptor.getValue().getUserId());
        assertEquals(4L, relationCaptor.getValue().getRoleId());
        assertNotNull(relationCaptor.getValue().getCreateTime());
    }

    @Test
    void registerShouldRejectDuplicateUsername() {
        when(userMapper.selectByUsername("admin")).thenReturn(new SysUser());
        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.register(registerDto("admin", "Admin@2026", "Admin@2026")));
        assertEquals(409, ex.getResultCode().getCode());
    }

    @Test
    void registerShouldRejectPasswordMismatch() {
        BusinessException ex = assertThrows(BusinessException.class,
                () -> authService.register(registerDto("newuser", "New@2026", "New@2027")));
        assertEquals(400, ex.getResultCode().getCode());
    }

    @Test
    void loginShouldCreateSessionAndLoadPermissions() {
        SysUser user = userWithPassword("admin", "Admin@2026", 1);
        when(userMapper.selectByUsername("admin")).thenReturn(user);
        SysRole role = new SysRole();
        role.setId(1L);
        role.setRoleCode("SUPER_ADMIN");
        when(roleMapper.selectByUserId(1L)).thenReturn(Collections.singletonList(role));
        SysPermission permission = new SysPermission();
        permission.setPermCode("user:add");
        when(permissionMapper.selectByUserId(1L)).thenReturn(Collections.singletonList(permission));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/auth/login");
        LoginDTO dto = loginDto("admin", "Admin@2026");
        LoginUser loginUser = authService.login(dto, request);

        assertEquals("admin", loginUser.getUsername());
        assertNotNull(request.getSession(false));
        assertNotNull(request.getSession(false).getAttribute(PermissionAspect.SESSION_KEY));
        verify(userMapper).updateLoginInfo(eq(1L), any(), anyString());
        verify(sysLogService).recordQuietly(any());
    }

    @Test
    void loginShouldRejectWrongPassword() {
        when(userMapper.selectByUsername("admin")).thenReturn(userWithPassword("admin", "Admin@2026", 1));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/auth/login");

        assertThrows(UnauthorizedException.class,
                () -> authService.login(loginDto("admin", "Wrong@2026"), request));
        verify(sysLogService).recordQuietly(any());
    }

    @Test
    void loginShouldRejectDisabledUser() {
        when(userMapper.selectByUsername("viewer")).thenReturn(userWithPassword("viewer", "Viewer@2026", 0));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/auth/login");

        assertThrows(ForbiddenException.class,
                () -> authService.login(loginDto("viewer", "Viewer@2026"), request));
    }

    @Test
    void currentUserWithoutSessionShouldThrowUnauthorized() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        assertThrows(UnauthorizedException.class, () -> authService.currentUser(request));
    }

    private RegisterDTO registerDto(String username, String password, String confirm) {
        RegisterDTO dto = new RegisterDTO();
        dto.setUsername(username);
        dto.setNickname("测试用户");
        dto.setPassword(password);
        dto.setConfirmPassword(confirm);
        return dto;
    }

    private LoginDTO loginDto(String username, String password) {
        LoginDTO dto = new LoginDTO();
        dto.setUsername(username);
        dto.setPassword(password);
        return dto;
    }

    private SysUser userWithPassword(String username, String rawPassword, int status) {
        String salt = PasswordUtil.generateSalt();
        SysUser user = new SysUser();
        user.setId(1L);
        user.setUsername(username);
        user.setNickname(username);
        user.setSalt(salt);
        user.setPassword(PasswordUtil.hash(salt, rawPassword));
        user.setStatus(status);
        return user;
    }
}
