<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>登录 · CMS 内容管理系统</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/app.css">
    <script>window.CTX = '${pageContext.request.contextPath}';</script>
    <script src="${pageContext.request.contextPath}/static/js/app.js"></script>
</head>
<body class="auth-body">
<div class="auth-card">
    <h1>CMS 内容管理系统</h1>
    <p class="subtitle">基于 Spring 6 + Spring MVC + MyBatis-Plus 的课程项目设计</p>
    <form id="loginForm" autocomplete="on">
        <div class="form-row">
            <label for="username"><span class="required" aria-hidden="true">*</span>用户名</label>
            <div class="field">
                <input type="text" id="username" name="username" placeholder="请输入用户名" maxlength="30"
                       autocomplete="username" required aria-required="true" autofocus>
            </div>
        </div>
        <div class="form-row">
            <label for="password"><span class="required" aria-hidden="true">*</span>密码</label>
            <div class="field">
                <input type="password" id="password" name="password" placeholder="请输入密码" maxlength="32"
                       autocomplete="current-password" required aria-required="true">
            </div>
        </div>
        <div class="form-row">
            <label></label>
            <div class="field">
                <button type="submit" class="btn primary" style="width:100%;justify-content:center;">登 录</button>
            </div>
        </div>
    </form>
    <div class="auth-footer">
        还没有账号？<a href="${pageContext.request.contextPath}/register">立即注册</a>
    </div>
    <div class="auth-footer text-muted" style="margin-top:8px;">
        演示账号：admin / Admin@2026
    </div>
</div>
<div id="toast" class="toast"></div>
<script>
    document.getElementById('loginForm').addEventListener('submit', async function (event) {
        event.preventDefault();
        var username = document.getElementById('username').value.trim();
        var password = document.getElementById('password').value;
        if (!username || !password) {
            CMS.toast('请输入用户名和密码', true);
            return;
        }
        try {
            await CMS.request('/api/auth/login', {
                method: 'POST',
                body: { username: username, password: password }
            });
            window.location.href = CMS.ctx + '/dashboard';
        } catch (e) {
            CMS.toast(e.message, true);
        }
    });
</script>
</body>
</html>
