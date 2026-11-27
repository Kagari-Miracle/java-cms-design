package com.example.cms.controller;

import com.example.cms.aspect.PermissionAspect;
import com.example.cms.common.Result;
import com.example.cms.dto.LoginUser;
import com.example.cms.service.MenuService;
import com.example.cms.vo.MenuVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 当前用户菜单接口。
 */
@RestController
@RequestMapping("/api/menus")
public class MenuController {

    private final MenuService menuService;

    public MenuController(MenuService menuService) {
        this.menuService = menuService;
    }

    @GetMapping("/current")
    public Result<List<MenuVO>> current() {
        LoginUser loginUser = PermissionAspect.currentUser();
        return Result.success(menuService.currentMenuTree(loginUser));
    }
}
