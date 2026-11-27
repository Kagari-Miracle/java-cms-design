package com.example.cms.service;

import com.example.cms.dto.LoginDTO;
import com.example.cms.dto.LoginUser;
import com.example.cms.dto.RegisterDTO;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 认证服务：注册、登录、退出、当前用户。
 */
public interface AuthService {

    void register(RegisterDTO dto);

    LoginUser login(LoginDTO dto, HttpServletRequest request);

    void logout(HttpServletRequest request);

    LoginUser currentUser(HttpServletRequest request);
}
