/* 公共前端逻辑：请求封装、菜单渲染、弹窗、提示。 */
(function () {
    'use strict';

    window.CMS = window.CMS || {};

    var CTX = window.CTX || '';

    function toast(message, isError) {
        var el = document.getElementById('toast');
        if (!el) {
            el = document.createElement('div');
            el.id = 'toast';
            el.className = 'toast';
            document.body.appendChild(el);
        }
        el.textContent = message || '';
        el.className = 'toast show' + (isError ? ' error' : '');
        clearTimeout(el._timer);
        el._timer = setTimeout(function () {
            el.className = 'toast';
        }, 2200);
    }

    async function request(url, options) {
        var config = Object.assign({ headers: {} }, options || {});
        if (config.body && typeof config.body !== 'string') {
            config.headers['Content-Type'] = 'application/json';
            config.body = JSON.stringify(config.body);
        }
        var response;
        try {
            response = await fetch(CTX + url, config);
        } catch (e) {
            throw new Error('网络异常，请稍后重试');
        }
        var payload = null;
        try {
            payload = await response.json();
        } catch (e) {
            payload = null;
        }
        if (response.status === 401) {
            window.location.href = CTX + '/login';
            throw new Error('登录已过期');
        }
        if (!payload) {
            throw new Error('服务返回格式异常');
        }
        if (payload.code !== 200) {
            throw new Error(payload.message || '操作失败');
        }
        return payload.data;
    }

    function escapeHtml(value) {
        if (value === null || value === undefined) {
            return '';
        }
        return String(value)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function formatTime(value) {
        if (!value) {
            return '-';
        }
        return String(value).replace('T', ' ').substring(0, 19);
    }

    function openModal(id) {
        var el = document.getElementById(id);
        if (el) {
            el.classList.add('show');
        }
    }

    function closeModal(id) {
        var el = document.getElementById(id);
        if (el) {
            el.classList.remove('show');
        }
    }

    function renderMenu(nodes, container, level) {
        var html = '';
        (nodes || []).forEach(function (node) {
            var hasChildren = node.children && node.children.length > 0;
            if (level === 0) {
                html += '<div class="menu-group-title">' + escapeHtml(node.name) + '</div>';
            } else {
                var active = node.path && location.pathname.indexOf(CTX + node.path) === 0 ? ' active' : '';
                html += '<a class="menu-item' + active + '" href="' + CTX + (node.path || '#') + '">'
                    + escapeHtml(node.name) + '</a>';
            }
            if (hasChildren) {
                html += renderMenu(node.children, container, level + 1);
            }
        });
        return html;
    }

    async function loadCurrentUser() {
        try {
            var user = await request('/api/auth/me');
            var nameEl = document.getElementById('currentUserName');
            var avatarEl = document.getElementById('currentUserAvatar');
            if (nameEl) {
                nameEl.textContent = user.nickname || user.username;
            }
            if (avatarEl) {
                avatarEl.textContent = (user.nickname || user.username || '?').substring(0, 1);
            }
            return user;
        } catch (e) {
            return null;
        }
    }

    async function loadMenus() {
        var nav = document.getElementById('menu');
        if (!nav) {
            return;
        }
        try {
            var menus = await request('/api/menus/current');
            nav.innerHTML = renderMenu(menus, nav, 0) || '<div class="menu-group-title">暂无菜单</div>';
        } catch (e) {
            nav.innerHTML = '<div class="menu-group-title">菜单加载失败</div>';
        }
    }

    function bindLogout() {
        var btn = document.getElementById('logoutBtn');
        if (!btn) {
            return;
        }
        btn.addEventListener('click', async function () {
            try {
                await request('/api/auth/logout', { method: 'POST' });
            } catch (e) {
                // 忽略退出异常，仍然回登录页
            }
            window.location.href = CTX + '/login';
        });
    }

    function statusTag(status) {
        return status === 1
            ? '<span class="tag green">启用</span>'
            : '<span class="tag gray">停用</span>';
    }

    function articleStatusTag(status) {
        var map = {
            0: '<span class="tag gray">草稿</span>',
            1: '<span class="tag orange">待审核</span>',
            2: '<span class="tag green">已发布</span>',
            3: '<span class="tag gray">已下架</span>',
            4: '<span class="tag red">已驳回</span>'
        };
        return map[status] || '-';
    }

    document.addEventListener('DOMContentLoaded', function () {
        if (document.body.classList.contains('app-body')) {
            loadCurrentUser();
            loadMenus();
            bindLogout();
        }
    });

    window.CMS = {
        ctx: CTX,
        request: request,
        toast: toast,
        escapeHtml: escapeHtml,
        formatTime: formatTime,
        openModal: openModal,
        closeModal: closeModal,
        statusTag: statusTag,
        articleStatusTag: articleStatusTag
    };
})();
