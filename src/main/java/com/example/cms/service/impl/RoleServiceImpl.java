package com.example.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.cms.common.BusinessException;
import com.example.cms.common.ForbiddenException;
import com.example.cms.common.ResultCode;
import com.example.cms.dto.RoleFormDTO;
import com.example.cms.entity.SysRole;
import com.example.cms.entity.SysRolePermission;
import com.example.cms.mapper.SysRoleMapper;
import com.example.cms.mapper.SysRolePermissionMapper;
import com.example.cms.service.RoleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 角色管理服务实现。
 */
@Service
public class RoleServiceImpl implements RoleService {

    private static final long SUPER_ADMIN_ROLE_ID = 1L;

    private final SysRoleMapper roleMapper;
    private final SysRolePermissionMapper rolePermissionMapper;

    public RoleServiceImpl(SysRoleMapper roleMapper, SysRolePermissionMapper rolePermissionMapper) {
        this.roleMapper = roleMapper;
        this.rolePermissionMapper = rolePermissionMapper;
    }

    @Override
    public List<SysRole> listEnabled() {
        return roleMapper.selectAllEnabled();
    }

    @Override
    public SysRole detail(Long id) {
        return requireRole(id);
    }

    @Override
    @Transactional
    public Long create(RoleFormDTO dto) {
        String code = dto.getRoleCode().trim();
        if (countByCode(code, null) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "角色编码已存在");
        }
        SysRole role = new SysRole();
        role.setRoleCode(code);
        role.setRoleName(dto.getRoleName().trim());
        role.setDescription(dto.getDescription());
        role.setSort(dto.getSort() == null ? 0 : dto.getSort());
        role.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        roleMapper.insert(role);
        return role.getId();
    }

    @Override
    @Transactional
    public void update(RoleFormDTO dto) {
        SysRole role = requireRole(dto.getId());
        String code = dto.getRoleCode().trim();
        if (dto.getId() == SUPER_ADMIN_ROLE_ID && !"SUPER_ADMIN".equals(code)) {
            throw new ForbiddenException("内置超级管理员角色编码不可修改");
        }
        if (countByCode(code, dto.getId()) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "角色编码已存在");
        }
        role.setRoleCode(code);
        role.setRoleName(dto.getRoleName().trim());
        role.setDescription(dto.getDescription());
        role.setSort(dto.getSort() == null ? role.getSort() : dto.getSort());
        role.setStatus(dto.getStatus() == null ? role.getStatus() : dto.getStatus());
        roleMapper.updateById(role);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (id == null || id == SUPER_ADMIN_ROLE_ID) {
            throw new ForbiddenException("内置超级管理员角色不可删除");
        }
        requireRole(id);
        if (roleMapper.countUsers(id) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该角色仍被用户引用，请先解除分配");
        }
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, id));
        roleMapper.deleteById(id);
    }

    @Override
    public List<Long> permissionIds(Long roleId) {
        requireRole(roleId);
        return roleMapper.selectPermissionIds(roleId);
    }

    @Override
    @Transactional
    public void assignPermissions(Long roleId, List<Long> permissionIds) {
        requireRole(roleId);
        rolePermissionMapper.delete(new LambdaQueryWrapper<SysRolePermission>()
                .eq(SysRolePermission::getRoleId, roleId));
        Set<Long> distinct = new LinkedHashSet<>(permissionIds == null ? new ArrayList<>() : permissionIds);
        LocalDateTime now = LocalDateTime.now();
        for (Long permissionId : distinct) {
            if (permissionId == null) {
                continue;
            }
            SysRolePermission relation = new SysRolePermission(roleId, permissionId);
            relation.setCreateTime(now);
            rolePermissionMapper.insert(relation);
        }
    }

    private long countByCode(String roleCode, Long excludeId) {
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, roleCode);
        if (excludeId != null) {
            wrapper.ne(SysRole::getId, excludeId);
        }
        return roleMapper.selectCount(wrapper);
    }

    private SysRole requireRole(Long id) {
        if (id == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "角色 ID 不能为空");
        }
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "角色不存在");
        }
        return role;
    }
}
