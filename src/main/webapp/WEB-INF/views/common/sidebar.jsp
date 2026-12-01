<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<header class="topbar">
    <div class="topbar-left">
        <button class="nav-toggle" id="navToggle" type="button"
                aria-controls="sidebar" aria-expanded="false" aria-label="打开导航菜单">
            <span class="nav-toggle-icon" aria-hidden="true">&#9776;</span>
            <span>菜单</span>
        </button>
        <div class="brand">CMS 内容管理系统</div>
    </div>
    <div class="user-area">
        <span class="avatar" id="currentUserAvatar" aria-hidden="true">?</span>
        <span id="currentUserName">加载中…</span>
        <button class="btn small" id="logoutBtn" type="button">退出登录</button>
    </div>
</header>
<div class="layout">
    <aside class="sidebar" id="sidebar" aria-label="主导航">
        <nav id="menu" aria-label="功能菜单">
            <div class="menu-group-title">菜单加载中…</div>
        </nav>
    </aside>
    <div class="sidebar-mask" id="sidebarMask"></div>
    <main class="content" id="mainContent" tabindex="-1">
