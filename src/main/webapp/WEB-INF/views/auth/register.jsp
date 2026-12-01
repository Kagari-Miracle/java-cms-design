<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>注册 · CMS 内容管理系统</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/app.css">
    <script>window.CTX = '${pageContext.request.contextPath}';</script>
    <script src="${pageContext.request.contextPath}/static/js/app.js"></script>
</head>
<body class="auth-body">
<div class="auth-card">
    <h1>注册账号</h1>
    <p class="subtitle">新账号默认分配「只读访客」角色，可由管理员调整</p>
    <form id="registerForm" autocomplete="on">
        <div class="form-row">
            <label for="username"><span class="required" aria-hidden="true">*</span>用户名</label>
            <div class="field">
                <input type="text" id="username" placeholder="字母、数字、下划线，3-30 位" maxlength="30"
                       autocomplete="username" required aria-required="true" autofocus>
            </div>
        </div>
        <div class="form-row">
            <label for="nickname"><span class="required" aria-hidden="true">*</span>昵称</label>
            <div class="field">
                <input type="text" id="nickname" placeholder="展示名称" maxlength="30"
                       autocomplete="nickname" required aria-required="true">
            </div>
        </div>
        <div class="form-row">
            <label for="email">邮箱</label>
            <div class="field">
                <input type="email" id="email" placeholder="选填" maxlength="100" autocomplete="email">
            </div>
        </div>
        <div class="form-row">
            <label for="password"><span class="required" aria-hidden="true">*</span>密码</label>
            <div class="field">
                <input type="password" id="password" placeholder="6-32 位" maxlength="32"
                       autocomplete="new-password" required aria-required="true">
            </div>
        </div>
        <div class="form-row">
            <label for="confirmPassword"><span class="required" aria-hidden="true">*</span>确认密码</label>
            <div class="field">
                <input type="password" id="confirmPassword" placeholder="再次输入密码" maxlength="32"
                       autocomplete="new-password" required aria-required="true">
            </div>
        </div>
        <div class="form-row">
            <label></label>
            <div class="field">
                <button type="submit" class="btn primary" style="width:100%;justify-content:center;">注 册</button>
            </div>
        </div>
    </form>
    <div class="auth-footer">
        已有账号？<a href="${pageContext.request.contextPath}/login">返回登录</a>
    </div>
</div>
<div id="toast" class="toast"></div>
<script>
    document.getElementById('registerForm').addEventListener('submit', async function (event) {
        event.preventDefault();
        var body = {
            username: document.getElementById('username').value.trim(),
            nickname: document.getElementById('nickname').value.trim(),
            email: document.getElementById('email').value.trim(),
            password: document.getElementById('password').value,
            confirmPassword: document.getElementById('confirmPassword').value
        };
        if (!body.username || !body.nickname || !body.password) {
            CMS.toast('请填写必填项', true);
            return;
        }
        if (body.password !== body.confirmPassword) {
            CMS.toast('两次输入的密码不一致', true);
            return;
        }
        try {
            await CMS.request('/api/auth/register', { method: 'POST', body: body });
            CMS.toast('注册成功，正在跳转登录');
            setTimeout(function () {
                window.location.href = CMS.ctx + '/login';
            }, 800);
        } catch (e) {
            CMS.toast(e.message, true);
        }
    });
</script>
</body>
</html>
