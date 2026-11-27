package com.example.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.cms.common.BusinessException;
import com.example.cms.common.ForbiddenException;
import com.example.cms.common.PageResult;
import com.example.cms.common.ResultCode;
import com.example.cms.dto.UserFormDTO;
import com.example.cms.dto.UserQueryDTO;
import com.example.cms.dto.UserRoleSummary;
import com.example.cms.dto.UserVO;
import com.example.cms.entity.SysRole;
import com.example.cms.entity.SysUser;
import com.example.cms.entity.SysUserRole;
import com.example.cms.mapper.SysRoleMapper;
import com.example.cms.mapper.SysUserMapper;
import com.example.cms.mapper.SysUserRoleMapper;
import com.example.cms.service.UserService;
import com.example.cms.util.PasswordUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户管理服务实现。
 */
@Service
public class UserServiceImpl implements UserService {

    private static final long BUILT_IN_ADMIN_ID = 1L;

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;

    public UserServiceImpl(SysUserMapper userMapper,
                           SysRoleMapper roleMapper,
                           SysUserRoleMapper userRoleMapper) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.userRoleMapper = userRoleMapper;
    }

    @Override
    public PageResult<UserVO> page(UserQueryDTO query) {
        long pageNum = Math.max(1L, query.getPageNum());
        long pageSize = Math.min(100L, Math.max(1L, query.getPageSize()));
        Page<SysUser> page = new Page<>(pageNum, pageSize);
        IPage<SysUser> result = userMapper.selectUserPage(page,
                query.getKeyword() == null || query.getKeyword().isBlank() ? null : query.getKeyword().trim(),
                query.getStatus());
        List<UserVO> records = result.getRecords().stream().map(this::toVO).collect(Collectors.toList());
        List<Long> userIds = result.getRecords().stream().map(SysUser::getId).collect(Collectors.toList());
        if (!userIds.isEmpty()) {
            Map<Long, String> roleMap = userMapper.selectRoleSummaries(userIds).stream()
                    .filter(item -> item.getRoleNames() != null)
                    .collect(Collectors.toMap(UserRoleSummary::getUserId, UserRoleSummary::getRoleNames,
                            (left, right) -> left));
            records.forEach(vo -> {
                String names = roleMap.get(vo.getId());
                if (names != null && !names.isBlank()) {
                    vo.setRoleNames(java.util.Arrays.asList(names.split(",")));
                }
            });
        }
        return new PageResult<>(result.getTotal(), result.getCurrent(), result.getSize(), records);
    }

    @Override
    public UserVO detail(Long id) {
        SysUser user = requireUser(id);
        UserVO vo = toVO(user);
        fillRoles(vo);
        return vo;
    }

    @Override
    @Transactional
    public Long create(UserFormDTO dto) {
        String username = dto.getUsername().trim();
        if (userMapper.selectByUsername(username) != null) {
            throw new BusinessException(ResultCode.CONFLICT, "用户名已存在");
        }
        if (dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "新增用户必须设置密码");
        }
        String salt = PasswordUtil.generateSalt();
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setNickname(dto.getNickname().trim());
        user.setSalt(salt);
        user.setPassword(PasswordUtil.hash(salt, dto.getPassword()));
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());
        userMapper.insert(user);
        if (dto.getRoleIds() != null && !dto.getRoleIds().isEmpty()) {
            assignRoles(user.getId(), dto.getRoleIds());
        }
        return user.getId();
    }

    @Override
    @Transactional
    public void update(UserFormDTO dto) {
        SysUser user = requireUser(dto.getId());
        user.setNickname(dto.getNickname().trim());
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setStatus(dto.getStatus() == null ? user.getStatus() : dto.getStatus());
        userMapper.updateById(user);
        if (dto.getRoleIds() != null) {
            assignRoles(user.getId(), dto.getRoleIds());
        }
    }

    @Override
    @Transactional
    public void delete(Long id, Long currentUserId) {
        if (id == null || id == BUILT_IN_ADMIN_ID) {
            throw new ForbiddenException("内置管理员账号不可删除");
        }
        if (currentUserId != null && currentUserId.equals(id)) {
            throw new ForbiddenException("不能删除当前登录账号");
        }
        SysUser user = requireUser(id);
        String suffix = "_d" + (System.currentTimeMillis() % 1000000L);
        String base = user.getUsername();
        if (base.length() + suffix.length() > 30) {
            base = base.substring(0, 30 - suffix.length());
        }
        String newUsername = base + suffix;
        String nickname = user.getNickname() == null ? "已删除用户" : user.getNickname();
        if (nickname.length() > 24) {
            nickname = nickname.substring(0, 24);
        }
        userMapper.logicDeleteWithRename(id, newUsername, nickname + "（已删除）");
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
    }

    @Override
    public void resetPassword(Long id, String newPassword) {
        if (newPassword == null || newPassword.length() < 6 || newPassword.length() > 32) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "密码长度需在 6-32 之间");
        }
        requireUser(id);
        String salt = PasswordUtil.generateSalt();
        userMapper.updatePassword(id, PasswordUtil.hash(salt, newPassword), salt);
    }

    @Override
    public List<Long> roleIds(Long userId) {
        return roleMapper.selectByUserId(userId).stream()
                .map(SysRole::getId)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void assignRoles(Long userId, List<Long> roleIds) {
        requireUser(userId);
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        Set<Long> distinct = new LinkedHashSet<>(roleIds == null ? new ArrayList<>() : roleIds);
        LocalDateTime now = LocalDateTime.now();
        for (Long roleId : distinct) {
            if (roleId == null) {
                continue;
            }
            SysUserRole userRole = new SysUserRole(userId, roleId);
            userRole.setCreateTime(now);
            userRoleMapper.insert(userRole);
        }
    }

    private SysUser requireUser(Long id) {
        if (id == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "用户 ID 不能为空");
        }
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private void fillRoles(UserVO vo) {
        List<SysRole> roles = roleMapper.selectByUserId(vo.getId());
        vo.setRoleIds(roles.stream().map(SysRole::getId).collect(Collectors.toList()));
        vo.setRoleNames(roles.stream().map(SysRole::getRoleName).collect(Collectors.toList()));
    }

    private UserVO toVO(SysUser user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());
        vo.setEmail(user.getEmail());
        vo.setPhone(user.getPhone());
        vo.setStatus(user.getStatus());
        vo.setLastLoginTime(user.getLastLoginTime());
        vo.setLastLoginIp(user.getLastLoginIp());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }
}
