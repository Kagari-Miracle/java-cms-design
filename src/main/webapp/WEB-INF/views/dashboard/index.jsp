<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="仪表盘"/>
<%@ include file="../common/head.jsp" %>
<%@ include file="../common/sidebar.jsp" %>

<div class="page-header">
    <h2>仪表盘</h2>
    <span class="hint">欢迎回来，<span id="welcomeName">…</span></span>
</div>

<div class="stat-grid" style="margin-bottom:18px;">
    <div class="stat-card">
        <div class="label">当前角色</div>
        <div class="value blue" id="roleCount">-</div>
        <div class="text-muted" id="roleNames" style="margin-top:6px;font-size:12px;">加载中…</div>
    </div>
    <div class="stat-card">
        <div class="label">我的权限点</div>
        <div class="value green" id="permissionCount">-</div>
        <div class="text-muted" style="margin-top:6px;font-size:12px;">来自角色授权集合</div>
    </div>
    <div class="stat-card">
        <div class="label">可见一级菜单</div>
        <div class="value orange" id="menuCount">-</div>
        <div class="text-muted" style="margin-top:6px;font-size:12px;">按当前权限过滤</div>
    </div>
    <div class="stat-card">
        <div class="label">登录账号</div>
        <div class="value" id="loginName" style="font-size:20px;">-</div>
        <div class="text-muted" style="margin-top:6px;font-size:12px;">会话有效期以容器配置为准</div>
    </div>
</div>

<div class="card">
    <div class="page-header" style="margin-bottom:10px;">
        <h2 style="font-size:16px;">快捷入口</h2>
    </div>
    <div class="toolbar" style="margin-bottom:0;">
        <a class="btn" href="${pageContext.request.contextPath}/content/article">文章管理</a>
        <a class="btn" href="${pageContext.request.contextPath}/content/category">分类管理</a>
        <a class="btn" href="${pageContext.request.contextPath}/system/users">用户管理</a>
        <a class="btn" href="${pageContext.request.contextPath}/system/roles">角色管理</a>
        <a class="btn" href="${pageContext.request.contextPath}/system/permissions">权限菜单</a>
        <a class="btn" href="${pageContext.request.contextPath}/logs/operation">操作日志</a>
        <a class="btn" href="${pageContext.request.contextPath}/logs/login">登录日志</a>
    </div>
</div>

<div class="card">
    <div class="page-header" style="margin-bottom:10px;">
        <h2 style="font-size:16px;">阶段说明</h2>
    </div>
    <p class="text-muted" style="line-height:1.9;font-size:13px;">
        当前为课设阶段二：已完成注册、登录、退出、RBAC 角色与权限、Spring AOP 接口级权限校验、
        操作日志与登录日志落库、统一返回与全局异常、JSR-303 参数校验、登录拦截器放行规则。
        文章、分类、标签、评论、附件、统计看板、Excel 导入导出、缓存、定时任务与系统配置在后续阶段实现。
    </p>
</div>

<script>
    (async function () {
        try {
            var user = await CMS.request('/api/auth/me');
            document.getElementById('welcomeName').textContent = user.nickname || user.username;
            document.getElementById('loginName').textContent = user.username;
            document.getElementById('roleCount').textContent = (user.roleCodes || []).length;
            document.getElementById('roleNames').textContent = (user.roleCodes || []).join(' / ') || '无角色';
            document.getElementById('permissionCount').textContent = (user.permissions || []).length;
            var menus = await CMS.request('/api/menus/current');
            document.getElementById('menuCount').textContent = menus.length;
        } catch (e) {
            CMS.toast(e.message, true);
        }
    })();
</script>

<%@ include file="../common/footer.jsp" %>
