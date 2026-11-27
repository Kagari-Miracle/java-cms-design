package com.example.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.cms.common.BusinessException;
import com.example.cms.common.ResultCode;
import com.example.cms.dto.PermissionFormDTO;
import com.example.cms.entity.SysPermission;
import com.example.cms.mapper.SysPermissionMapper;
import com.example.cms.service.PermissionService;
import com.example.cms.util.MenuTreeUtil;
import com.example.cms.vo.MenuVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 权限 / 菜单管理服务实现。
 */
@Service
public class PermissionServiceImpl implements PermissionService {

    private final SysPermissionMapper permissionMapper;

    public PermissionServiceImpl(SysPermissionMapper permissionMapper) {
        this.permissionMapper = permissionMapper;
    }

    @Override
    public List<SysPermission> listAll() {
        return permissionMapper.selectAllOrdered();
    }

    @Override
    public List<MenuVO> tree() {
        return MenuTreeUtil.build(listAll());
    }

    @Override
    public SysPermission detail(Long id) {
        return requirePermission(id);
    }

    @Override
    @Transactional
    public Long create(PermissionFormDTO dto) {
        String code = dto.getPermCode().trim();
        if (countByCode(code, null) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "权限标识已存在");
        }
        Long parentId = dto.getParentId() == null ? 0L : dto.getParentId();
        if (parentId > 0 && permissionMapper.selectById(parentId) == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "父权限不存在");
        }
        SysPermission permission = new SysPermission();
        copy(dto, permission);
        permission.setParentId(parentId);
        permissionMapper.insert(permission);
        return permission.getId();
    }

    @Override
    @Transactional
    public void update(PermissionFormDTO dto) {
        SysPermission permission = requirePermission(dto.getId());
        String code = dto.getPermCode().trim();
        if (countByCode(code, dto.getId()) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "权限标识已存在");
        }
        Long parentId = dto.getParentId() == null ? 0L : dto.getParentId();
        if (parentId.equals(dto.getId())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "父权限不能是自己");
        }
        if (parentId > 0 && isDescendant(dto.getId(), parentId)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "不能把权限移动到自己的子节点下");
        }
        copy(dto, permission);
        permission.setParentId(parentId);
        permissionMapper.updateById(permission);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        requirePermission(id);
        if (permissionMapper.countChildren(id) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "存在子权限，不能删除");
        }
        if (permissionMapper.countRoleRefs(id) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "权限已被角色引用，不能删除");
        }
        permissionMapper.deleteById(id);
    }

    @Override
    public List<SysPermission> listByUser(Long userId) {
        return permissionMapper.selectByUserId(userId);
    }

    private boolean isDescendant(Long id, Long candidateParentId) {
        Map<Long, Long> parentMap = new HashMap<>();
        for (SysPermission permission : listAll()) {
            parentMap.put(permission.getId(), permission.getParentId() == null ? 0L : permission.getParentId());
        }
        Long cursor = candidateParentId;
        int guard = 0;
        while (cursor != null && cursor > 0 && guard++ < 100) {
            if (cursor.equals(id)) {
                return true;
            }
            cursor = parentMap.get(cursor);
        }
        return false;
    }

    private long countByCode(String permCode, Long excludeId) {
        LambdaQueryWrapper<SysPermission> wrapper = new LambdaQueryWrapper<SysPermission>()
                .eq(SysPermission::getPermCode, permCode);
        if (excludeId != null) {
            wrapper.ne(SysPermission::getId, excludeId);
        }
        return permissionMapper.selectCount(wrapper);
    }

    private void copy(PermissionFormDTO dto, SysPermission permission) {
        permission.setPermCode(dto.getPermCode().trim());
        permission.setPermName(dto.getPermName().trim());
        permission.setPermType(dto.getPermType());
        permission.setPath(dto.getPath());
        permission.setComponent(dto.getComponent());
        permission.setHttpMethod(dto.getHttpMethod());
        permission.setIcon(dto.getIcon());
        permission.setSort(dto.getSort() == null ? 0 : dto.getSort());
        permission.setVisible(dto.getVisible() == null ? 1 : dto.getVisible());
        permission.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
    }

    private SysPermission requirePermission(Long id) {
        if (id == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "权限 ID 不能为空");
        }
        SysPermission permission = permissionMapper.selectById(id);
        if (permission == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "权限不存在");
        }
        return permission;
    }
}
