package com.example.cms.service.impl;

import com.example.cms.dto.LoginUser;
import com.example.cms.entity.SysPermission;
import com.example.cms.mapper.SysPermissionMapper;
import com.example.cms.service.MenuService;
import com.example.cms.util.MenuTreeUtil;
import com.example.cms.vo.MenuVO;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 当前用户菜单实现：按权限过滤后一次组装成树。
 */
@Service
public class MenuServiceImpl implements MenuService {

    private final SysPermissionMapper permissionMapper;

    public MenuServiceImpl(SysPermissionMapper permissionMapper) {
        this.permissionMapper = permissionMapper;
    }

    @Override
    public List<MenuVO> currentMenuTree(LoginUser loginUser) {
        List<SysPermission> permissions = loginUser.isSuperAdmin()
                ? permissionMapper.selectAllOrdered()
                : permissionMapper.selectByUserId(loginUser.getUserId());
        List<SysPermission> menus = permissions.stream()
                .filter(p -> p.getPermType() != null && p.getPermType() == 1)
                .filter(p -> p.getVisible() == null || p.getVisible() == 1)
                .filter(p -> p.getStatus() == null || p.getStatus() == 1)
                .collect(Collectors.toList());
        return MenuTreeUtil.build(menus);
    }
}
