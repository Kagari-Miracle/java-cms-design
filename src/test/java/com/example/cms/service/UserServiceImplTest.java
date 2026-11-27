package com.example.cms.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cms.common.ForbiddenException;
import com.example.cms.common.PageResult;
import com.example.cms.dto.UserQueryDTO;
import com.example.cms.dto.UserRoleSummary;
import com.example.cms.dto.UserVO;
import com.example.cms.entity.SysUser;
import com.example.cms.entity.SysUserRole;
import com.example.cms.mapper.SysRoleMapper;
import com.example.cms.mapper.SysUserMapper;
import com.example.cms.mapper.SysUserRoleMapper;
import com.example.cms.service.impl.UserServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserServiceImplTest {

    private SysUserMapper userMapper;
    private SysRoleMapper roleMapper;
    private SysUserRoleMapper userRoleMapper;
    private UserServiceImpl userService;

    @BeforeEach
    void setUp() {
        userMapper = Mockito.mock(SysUserMapper.class);
        roleMapper = Mockito.mock(SysRoleMapper.class);
        userRoleMapper = Mockito.mock(SysUserRoleMapper.class);
        userService = new UserServiceImpl(userMapper, roleMapper, userRoleMapper);
    }

    @Test
    void pageShouldHideSensitiveFieldsAndFillRoleNames() {
        SysUser user = new SysUser();
        user.setId(2L);
        user.setUsername("editor");
        user.setNickname("内容编辑");
        user.setPassword("secret-hash");
        user.setSalt("salt");
        user.setStatus(1);

        Page<SysUser> page = new Page<>(1, 10, 1);
        page.setRecords(Collections.singletonList(user));
        when(userMapper.selectUserPage(any(), any(), any())).thenReturn(page);

        UserRoleSummary summary = new UserRoleSummary();
        summary.setUserId(2L);
        summary.setRoleNames("内容编辑,审核员");
        when(userMapper.selectRoleSummaries(anyList())).thenReturn(Collections.singletonList(summary));

        UserQueryDTO query = new UserQueryDTO();
        PageResult<UserVO> result = userService.page(query);

        assertEquals(1, result.getTotal());
        assertEquals("editor", result.getRecords().get(0).getUsername());
        assertEquals(Arrays.asList("内容编辑", "审核员"), result.getRecords().get(0).getRoleNames());
    }

    @Test
    void deleteBuiltInAdminShouldBeRejected() {
        assertThrows(ForbiddenException.class, () -> userService.delete(1L, 2L));
    }

    @Test
    void deleteSelfShouldBeRejected() {
        assertThrows(ForbiddenException.class, () -> userService.delete(2L, 2L));
    }

    @Test
    void deleteShouldRenameUsernameAndRemoveRoles() {
        SysUser user = new SysUser();
        user.setId(2L);
        user.setUsername("editor");
        user.setNickname("内容编辑");
        when(userMapper.selectById(2L)).thenReturn(user);

        userService.delete(2L, 1L);

        ArgumentCaptor<String> usernameCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> nicknameCaptor = ArgumentCaptor.forClass(String.class);
        verify(userMapper).logicDeleteWithRename(eq(2L), usernameCaptor.capture(), nicknameCaptor.capture());
        assertTrue(usernameCaptor.getValue().startsWith("editor_d"));
        assertTrue(nicknameCaptor.getValue().contains("已删除"));
        verify(userRoleMapper).delete(any());
    }

    @Test
    void assignRolesShouldDeduplicate() {
        SysUser user = new SysUser();
        user.setId(2L);
        when(userMapper.selectById(2L)).thenReturn(user);

        userService.assignRoles(2L, Arrays.asList(2L, 3L, 2L));

        verify(userRoleMapper).delete(any());
        verify(userRoleMapper, times(2)).insert(any(SysUserRole.class));
    }

    @Test
    void roleIdsShouldReturnRoleList() {
        com.example.cms.entity.SysRole role = new com.example.cms.entity.SysRole();
        role.setId(3L);
        when(roleMapper.selectByUserId(2L)).thenReturn(List.of(role));
        assertEquals(List.of(3L), userService.roleIds(2L));
    }
}
