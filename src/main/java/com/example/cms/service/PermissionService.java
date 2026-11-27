package com.example.cms.service;

import com.example.cms.dto.PermissionFormDTO;
import com.example.cms.entity.SysPermission;
import com.example.cms.vo.MenuVO;

import java.util.List;

/**
 * 权限 / 菜单管理服务。
 */
public interface PermissionService {

    List<SysPermission> listAll();

    List<MenuVO> tree();

    SysPermission detail(Long id);

    Long create(PermissionFormDTO dto);

    void update(PermissionFormDTO dto);

    void delete(Long id);

    List<SysPermission> listByUser(Long userId);
}
