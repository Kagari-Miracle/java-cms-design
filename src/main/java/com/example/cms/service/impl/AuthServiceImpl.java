package com.example.cms.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.cms.aspect.PermissionAspect;
import com.example.cms.common.BusinessException;
import com.example.cms.common.ForbiddenException;
import com.example.cms.common.ResultCode;
import com.example.cms.common.UnauthorizedException;
import com.example.cms.dto.LoginDTO;
import com.example.cms.dto.LoginUser;
import com.example.cms.dto.RegisterDTO;
import com.example.cms.entity.SysLog;
import com.example.cms.entity.SysPermission;
import com.example.cms.entity.SysRole;
import com.example.cms.entity.SysUser;
import com.example.cms.entity.SysUserRole;
import com.example.cms.mapper.SysPermissionMapper;
import com.example.cms.mapper.SysRoleMapper;
import com.example.cms.mapper.SysUserMapper;
import com.example.cms.mapper.SysUserRoleMapper;
import com.example.cms.service.AuthService;
import com.example.cms.service.SysLogService;
import com.example.cms.util.IpUtil;
import com.example.cms.util.PasswordUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 认证服务实现。
 */
@Service
public class AuthServiceImpl implements AuthService {

    private static final String DEFAULT_ROLE_CODE = "VIEWER";

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysPermissionMapper permissionMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysLogService sysLogService;

    public AuthServiceImpl(SysUserMapper userMapper,
                           SysRoleMapper roleMapper,
                           SysPermissionMapper permissionMapper,
                           SysUserRoleMapper userRoleMapper,
                           SysLogService sysLogService) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.permissionMapper = permissionMapper;
        this.userRoleMapper = userRoleMapper;
        this.sysLogService = sysLogService;
    }

    @Override
    @Transactional
    public void register(RegisterDTO dto) {
        String username = dto.getUsername() == null ? "" : dto.getUsername().trim();
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "两次输入的密码不一致");
        }
        if (userMapper.selectByUsername(username) != null) {
            throw new BusinessException(ResultCode.CONFLICT, "用户名已存在");
        }
        SysRole defaultRole = roleMapper.selectOne(
                new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleCode, DEFAULT_ROLE_CODE).last("LIMIT 1"));
        if (defaultRole == null) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "系统缺少默认角色 VIEWER");
        }

        String salt = PasswordUtil.generateSalt();
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setNickname(dto.getNickname().trim());
        user.setSalt(salt);
        user.setPassword(PasswordUtil.hash(salt, dto.getPassword()));
        user.setEmail(dto.getEmail());
        user.setStatus(1);
        userMapper.insert(user);

        SysUserRole userRole = new SysUserRole(user.getId(), defaultRole.getId());
        userRole.setCreateTime(LocalDateTime.now());
        userRoleMapper.insert(userRole);
    }

    @Override
    public LoginUser login(LoginDTO dto, HttpServletRequest request) {
        String username = dto.getUsername() == null ? "" : dto.getUsername().trim();
        SysUser user = userMapper.selectByUsername(username);
        if (user == null || !PasswordUtil.matches(user.getSalt(), dto.getPassword(), user.getPassword())) {
            writeLoginLog(null, username, "登录失败", 401, "用户名或密码错误", request);
            throw new UnauthorizedException("用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            writeLoginLog(user.getId(), username, "登录失败", 403, "账号已被禁用", request);
            throw new ForbiddenException("账号已被禁用，请联系管理员");
        }

        List<SysRole> roles = roleMapper.selectByUserId(user.getId());
        List<String> roleCodes = roles.stream().map(SysRole::getRoleCode).collect(Collectors.toList());
        List<SysPermission> permissions = permissionMapper.selectByUserId(user.getId());
        Set<String> permissionCodes = permissions.stream()
                .map(SysPermission::getPermCode)
                .filter(code -> code != null && !code.isBlank())
                .collect(Collectors.toCollection(HashSet::new));

        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(user.getId());
        loginUser.setUsername(user.getUsername());
        loginUser.setNickname(user.getNickname());
        loginUser.setRoleCodes(roleCodes);
        loginUser.setPermissions(permissionCodes);

        HttpSession session = request.getSession(true);
        session.setAttribute(PermissionAspect.SESSION_KEY, loginUser);

        String ip = IpUtil.getClientIp(request);
        userMapper.updateLoginInfo(user.getId(), LocalDateTime.now(), ip);
        writeLoginLog(user.getId(), username, "登录成功", 200, "登录成功", request);
        return loginUser;
    }

    @Override
    public void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            Object value = session.getAttribute(PermissionAspect.SESSION_KEY);
            if (value instanceof LoginUser loginUser) {
                writeLoginLog(loginUser.getUserId(), loginUser.getUsername(), "退出登录", 200, "退出登录", request);
            }
            session.invalidate();
        }
    }

    @Override
    public LoginUser currentUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object value = session == null ? null : session.getAttribute(PermissionAspect.SESSION_KEY);
        if (value instanceof LoginUser loginUser) {
            return loginUser;
        }
        throw new UnauthorizedException();
    }

    private void writeLoginLog(Long userId, String username, String operation,
                               int resultCode, String message, HttpServletRequest request) {
        SysLog sysLog = new SysLog();
        sysLog.setLogType(2);
        sysLog.setUserId(userId);
        sysLog.setUsername(username);
        sysLog.setModule("认证");
        sysLog.setOperation(operation);
        sysLog.setHttpMethod(request.getMethod());
        sysLog.setUri(request.getRequestURI());
        sysLog.setIp(IpUtil.getClientIp(request));
        sysLog.setUserAgent(request.getHeader("User-Agent"));
        sysLog.setResultCode(resultCode);
        sysLog.setResultMsg(message);
        sysLog.setDurationMs(0);
        sysLog.setCreateTime(LocalDateTime.now());
        sysLogService.recordQuietly(sysLog);
    }
}
