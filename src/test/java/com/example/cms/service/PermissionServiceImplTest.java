package com.example.cms.service;

import com.example.cms.common.BusinessException;
import com.example.cms.dto.PermissionFormDTO;
import com.example.cms.entity.SysPermission;
import com.example.cms.mapper.SysPermissionMapper;
import com.example.cms.service.impl.PermissionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class PermissionServiceImplTest {

    private SysPermissionMapper permissionMapper;
    private PermissionServiceImpl permissionService;

    @BeforeEach
    void setUp() {
        permissionMapper = Mockito.mock(SysPermissionMapper.class);
        permissionService = new PermissionServiceImpl(permissionMapper);
    }

    @Test
    void createShouldRejectDuplicateCode() {
        when(permissionMapper.selectCount(any())).thenReturn(1L);
        BusinessException ex = assertThrows(BusinessException.class,
                () -> permissionService.create(form("article:audit")));
        assertEquals(409, ex.getResultCode().getCode());
    }

    @Test
    void deleteShouldRejectWhenChildrenExist() {
        SysPermission permission = permission(5L, 4L);
        when(permissionMapper.selectById(5L)).thenReturn(permission);
        when(permissionMapper.countChildren(5L)).thenReturn(1);

        BusinessException ex = assertThrows(BusinessException.class, () -> permissionService.delete(5L));
        assertEquals(409, ex.getResultCode().getCode());
    }

    @Test
    void deleteShouldRejectWhenRoleStillReferences() {
        SysPermission permission = permission(5L, 4L);
        when(permissionMapper.selectById(5L)).thenReturn(permission);
        when(permissionMapper.countChildren(5L)).thenReturn(0);
        when(permissionMapper.countRoleRefs(5L)).thenReturn(2);

        BusinessException ex = assertThrows(BusinessException.class, () -> permissionService.delete(5L));
        assertEquals(409, ex.getResultCode().getCode());
    }

    @Test
    void updateShouldRejectCircularParent() {
        SysPermission root = permission(1L, 0L);
        SysPermission child = permission(2L, 1L);
        when(permissionMapper.selectById(1L)).thenReturn(root);
        when(permissionMapper.selectCount(any())).thenReturn(0L);
        when(permissionMapper.selectAllOrdered()).thenReturn(Arrays.asList(root, child));

        PermissionFormDTO dto = form("content");
        dto.setId(1L);
        dto.setParentId(2L);

        BusinessException ex = assertThrows(BusinessException.class, () -> permissionService.update(dto));
        assertEquals(400, ex.getResultCode().getCode());
    }

    private PermissionFormDTO form(String code) {
        PermissionFormDTO dto = new PermissionFormDTO();
        dto.setPermCode(code);
        dto.setPermName("测试权限");
        dto.setPermType(3);
        dto.setParentId(0L);
        return dto;
    }

    private SysPermission permission(Long id, Long parentId) {
        SysPermission permission = new SysPermission();
        permission.setId(id);
        permission.setParentId(parentId);
        permission.setPermCode("p" + id);
        permission.setPermName("权限" + id);
        permission.setPermType(1);
        permission.setSort(0);
        permission.setVisible(1);
        permission.setStatus(1);
        return permission;
    }
}
