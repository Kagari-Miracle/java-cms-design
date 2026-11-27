package com.example.cms.service;

import com.example.cms.dto.LoginUser;
import com.example.cms.entity.SysPermission;
import com.example.cms.mapper.SysPermissionMapper;
import com.example.cms.service.impl.MenuServiceImpl;
import com.example.cms.vo.MenuVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class MenuServiceImplTest {

    private SysPermissionMapper permissionMapper;
    private MenuServiceImpl menuService;

    @BeforeEach
    void setUp() {
        permissionMapper = Mockito.mock(SysPermissionMapper.class);
        menuService = new MenuServiceImpl(permissionMapper);
    }

    @Test
    void superAdminShouldSeeAllVisibleMenus() {
        when(permissionMapper.selectAllOrdered()).thenReturn(Arrays.asList(
                menu(1L, 0L, 1, 1),
                menu(11L, 1L, 1, 1),
                menu(12L, 1L, 1, 0),
                button(101L, 11L)
        ));

        LoginUser admin = new LoginUser();
        admin.setUserId(1L);
        admin.setRoleCodes(Collections.singletonList("SUPER_ADMIN"));

        List<MenuVO> tree = menuService.currentMenuTree(admin);
        assertEquals(1, tree.size());
        assertEquals(1L, tree.get(0).getId());
        assertEquals(1, tree.get(0).getChildren().size());
        assertEquals(11L, tree.get(0).getChildren().get(0).getId());
    }

    @Test
    void normalUserShouldOnlySeeGrantedMenus() {
        when(permissionMapper.selectByUserId(2L)).thenReturn(Arrays.asList(
                menu(1L, 0L, 1, 1),
                menu(11L, 1L, 1, 1),
                menu(12L, 1L, 1, 1),
                button(101L, 11L)
        ));

        LoginUser user = new LoginUser();
        user.setUserId(2L);
        user.setRoleCodes(Collections.singletonList("CONTENT_EDITOR"));

        List<MenuVO> tree = menuService.currentMenuTree(user);
        assertEquals(1, tree.size());
        assertEquals(2, tree.get(0).getChildren().size());
    }

    private SysPermission menu(Long id, Long parentId, int type, int visible) {
        SysPermission permission = new SysPermission();
        permission.setId(id);
        permission.setParentId(parentId);
        permission.setPermType(type);
        permission.setVisible(visible);
        permission.setStatus(1);
        permission.setPermName("菜单" + id);
        permission.setPath("/menu/" + id);
        permission.setSort(id.intValue());
        return permission;
    }

    private SysPermission button(Long id, Long parentId) {
        return menu(id, parentId, 2, 1);
    }
}
