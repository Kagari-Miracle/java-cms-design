package com.example.cms.service;

import com.example.cms.dto.LoginUser;
import com.example.cms.vo.MenuVO;

import java.util.List;

/**
 * 当前用户菜单服务。
 */
public interface MenuService {

    List<MenuVO> currentMenuTree(LoginUser loginUser);
}
