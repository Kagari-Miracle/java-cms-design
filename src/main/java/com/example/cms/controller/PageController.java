package com.example.cms.controller;

import com.example.cms.aspect.PermissionAspect;
import com.example.cms.dto.LoginUser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * JSP 页面路由。页面本身由登录拦截器保护，未登录会跳转 /login。
 */
@Controller
public class PageController {

    @GetMapping("/")
    public String index() {
        return "redirect:/dashboard";
    }

    @GetMapping("/login")
    public String login(HttpServletRequest request) {
        return isLoggedIn(request) ? "redirect:/dashboard" : "auth/login";
    }

    @GetMapping("/register")
    public String register(HttpServletRequest request) {
        return isLoggedIn(request) ? "redirect:/dashboard" : "auth/register";
    }

    @GetMapping("/dashboard")
    public String dashboard() {
        return "dashboard/index";
    }

    @GetMapping({"/system/users", "/system/user"})
    public String users() {
        return "system/user";
    }

    @GetMapping("/content/article")
    public String articleList() {
        return "content/article/list";
    }

    @GetMapping("/content/article/edit")
    public String articleEdit() {
        return "content/article/edit";
    }

    @GetMapping("/content/category")
    public String categoryTree() {
        return "content/category/index";
    }

    @GetMapping("/content/tag")
    public String tagList() {
        return "content/tag/index";
    }

    @GetMapping("/content/comment")
    public String commentList() {
        return "content/comment/index";
    }

    @GetMapping("/content/attachment")
    public String attachmentList() {
        return "content/attachment/index";
    }

    @GetMapping({"/system/roles", "/system/role"})
    public String roles() {
        return "system/role";
    }

    @GetMapping({"/system/permissions", "/system/permission"})
    public String permissions() {
        return "system/permission";
    }

    @GetMapping("/system/config")
    public String systemConfig() {
        return "system/config";
    }

    @GetMapping("/system/job")
    public String scheduledJobs() {
        return "system/job";
    }

    @GetMapping({"/logs/operation", "/log/operation"})
    public String operationLogs() {
        return "log/operation";
    }

    @GetMapping({"/logs/login", "/log/login"})
    public String loginLogs() {
        return "log/login";
    }

    @GetMapping("/api-docs")
    public String apiDocs() {
        return "system/api-doc";
    }

    private boolean isLoggedIn(HttpServletRequest request) {
        LoginUser loginUser = PermissionAspect.currentUser();
        return loginUser != null;
    }
}
