/* 公共前端逻辑：请求封装、菜单渲染、弹窗、提示。 */
(function () {
    'use strict';

    window.CMS = window.CMS || {};

    var CTX = window.CTX || '';
    var currentUser = null;
    var userReadyResolve;
    /** 当前登录用户加载完成的信号，页面按权限渲染时先等它。 */
    var userReady = new Promise(function (resolve) {
        userReadyResolve = resolve;
    });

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
        var isFormData = typeof FormData !== 'undefined' && config.body instanceof FormData;
        // FormData 由浏览器自动生成 multipart 边界，不能手动设置 Content-Type
        if (config.body && !isFormData && typeof config.body !== 'string') {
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
            currentUser = user;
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
        } finally {
            userReadyResolve(currentUser);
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

    function commentStatusTag(status) {
        var map = {
            0: '<span class="tag orange">待审核</span>',
            1: '<span class="tag green">已通过</span>',
            2: '<span class="tag red">已拒绝</span>'
        };
        return map[status] || '-';
    }

    /** 把字节数格式化为 B / KB / MB，附件列表使用。 */
    function formatFileSize(bytes) {
        if (bytes === null || bytes === undefined) {
            return '-';
        }
        var size = Number(bytes);
        if (isNaN(size) || size < 0) {
            return '-';
        }
        if (size < 1024) {
            return size + ' B';
        }
        if (size < 1024 * 1024) {
            return (size / 1024).toFixed(1) + ' KB';
        }
        return (size / 1024 / 1024).toFixed(2) + ' MB';
    }

    /** 超级管理员拥有全部权限；其他人按会话中的权限码判断。 */
    function hasPermission(code) {
        if (!currentUser) {
            return false;
        }
        if (currentUser.superAdmin) {
            return true;
        }
        var roles = currentUser.roleCodes || [];
        if (roles.indexOf('SUPER_ADMIN') >= 0) {
            return true;
        }
        return (currentUser.permissions || []).indexOf(code) >= 0;
    }

    /** 把分类 / 权限等树形数据压平成带层级的列表，供下拉框缩进展示。 */
    function flattenTree(nodes, depth, output) {
        var list = output || [];
        (nodes || []).forEach(function (node) {
            list.push({ node: node, depth: depth });
            if (node.children && node.children.length > 0) {
                flattenTree(node.children, depth + 1, list);
            }
        });
        return list;
    }

    /**
     * 生成层级下拉选项。excludeIds 用于编辑分类时排除自身及后代，避免把父级选成自己的子级。
     */
    function categoryOptions(nodes, selectedId, excludeIds, placeholder) {
        var excluded = {};
        (excludeIds || []).forEach(function (id) {
            excluded[String(id)] = true;
        });
        var options = [];
        if (placeholder) {
            options.push('<option value="">' + escapeHtml(placeholder) + '</option>');
        }
        flattenTree(nodes, 0).forEach(function (item) {
            var node = item.node;
            if (excluded[String(node.id)]) {
                return;
            }
            var indent = new Array(item.depth + 1).join('　');
            var selected = selectedId !== null && selectedId !== undefined
                && String(node.id) === String(selectedId) ? ' selected' : '';
            var disabled = node.status === 0 ? '（已停用）' : '';
            options.push('<option value="' + node.id + '"' + selected + '>' + indent
                + escapeHtml(node.name) + disabled + '</option>');
        });
        return options.join('');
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
        articleStatusTag: articleStatusTag,
        commentStatusTag: commentStatusTag,
        formatFileSize: formatFileSize,
        hasPermission: hasPermission,
        flattenTree: flattenTree,
        categoryOptions: categoryOptions,
        userReady: userReady,
        getCurrentUser: function () {
            return currentUser;
        }
    };
})();
