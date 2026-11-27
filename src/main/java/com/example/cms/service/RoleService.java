package com.example.cms.service;

import com.example.cms.dto.RoleFormDTO;
import com.example.cms.entity.SysRole;

import java.util.List;

/**
 * 角色管理服务。
 */
public interface RoleService {

    List<SysRole> listEnabled();

    SysRole detail(Long id);

    Long create(RoleFormDTO dto);

    void update(RoleFormDTO dto);

    void delete(Long id);

    List<Long> permissionIds(Long roleId);

    void assignPermissions(Long roleId, List<Long> permissionIds);
}
