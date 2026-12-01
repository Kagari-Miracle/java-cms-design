/* 公共前端逻辑：请求封装、菜单渲染、弹窗、提示。 */
(function () {
    'use strict';

    window.CMS = window.CMS || {};

    var CTX = window.CTX || '';
    var currentUser = null;
    var lastFocused = null;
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
            el.setAttribute('role', 'status');
            el.setAttribute('aria-live', 'polite');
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
        if (!el) {
            return;
        }
        lastFocused = document.activeElement;
        el.classList.add('show');
        var dialog = el.querySelector('.modal');
        if (dialog) {
            var primary = dialog.querySelector('input:not([type="hidden"]), select, textarea');
            var items = focusableIn(dialog);
            (primary || items[0] || dialog).focus();
        }
    }

    function closeModal(id) {
        var el = document.getElementById(id);
        if (!el || !el.classList.contains('show')) {
            return;
        }
        el.classList.remove('show');
        if (lastFocused && typeof lastFocused.focus === 'function') {
            lastFocused.focus();
            lastFocused = null;
        }
    }

    /** 收集容器内可见、可聚焦的元素，用于弹窗打开时定位首个焦点与 Tab 循环。 */
    function focusableIn(container) {
        var selector = 'a[href], button:not([disabled]), input:not([type="hidden"]):not([disabled]),'
            + ' select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])';
        return Array.prototype.slice.call(container.querySelectorAll(selector)).filter(function (el) {
            return el.offsetWidth > 0 || el.offsetHeight > 0;
        });
    }

    /* 弹窗打开时按 Esc 关闭、Tab 在弹窗内循环；点击遮罩空白处也关闭。 */
    document.addEventListener('keydown', function (event) {
        var openMask = document.querySelector('.modal-mask.show');
        if (!openMask) {
            return;
        }
        if (event.key === 'Escape') {
            event.preventDefault();
            closeModal(openMask.id);
            return;
        }
        if (event.key !== 'Tab') {
            return;
        }
        var dialog = openMask.querySelector('.modal');
        var items = dialog ? focusableIn(dialog) : [];
        if (items.length === 0) {
            return;
        }
        var first = items[0];
        var last = items[items.length - 1];
        if (event.shiftKey && document.activeElement === first) {
            event.preventDefault();
            last.focus();
        } else if (!event.shiftKey && document.activeElement === last) {
            event.preventDefault();
            first.focus();
        }
    });

    document.addEventListener('click', function (event) {
        if (event.target.classList && event.target.classList.contains('modal-mask')) {
            closeModal(event.target.id);
        }
    });

    function renderMenu(nodes, container, level) {
        var html = '';
        (nodes || []).forEach(function (node) {
            var hasChildren = node.children && node.children.length > 0;
            if (level === 0) {
                html += '<div class="menu-group-title">' + escapeHtml(node.name) + '</div>';
            } else {
                var active = node.path && location.pathname.indexOf(CTX + node.path) === 0 ? ' active' : '';
                var current = active ? ' aria-current="page"' : '';
                html += '<a class="menu-item' + active + '" href="' + CTX + (node.path || '#') + '"'
                    + current + '>' + escapeHtml(node.name) + '</a>';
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

    /** 窄屏侧栏抽屉：切换开合、遮罩关闭、Esc 关闭、点击菜单后自动收起。 */
    function setupResponsiveNav() {
        var toggle = document.getElementById('navToggle');
        var sidebar = document.getElementById('sidebar');
        var mask = document.getElementById('sidebarMask');
        if (!toggle || !sidebar) {
            return;
        }

        function setOpen(open) {
            sidebar.classList.toggle('open', open);
            if (mask) {
                mask.classList.toggle('show', open);
            }
            toggle.setAttribute('aria-expanded', open ? 'true' : 'false');
            toggle.setAttribute('aria-label', open ? '关闭导航菜单' : '打开导航菜单');
            if (open) {
                var first = sidebar.querySelector('a.menu-item');
                if (first) {
                    first.focus();
                }
            }
        }

        toggle.addEventListener('click', function () {
            var open = !sidebar.classList.contains('open');
            setOpen(open);
            if (!open) {
                toggle.focus();
            }
        });

        if (mask) {
            mask.addEventListener('click', function () {
                setOpen(false);
                toggle.focus();
            });
        }

        sidebar.addEventListener('click', function (event) {
            if (event.target.closest('a.menu-item')) {
                setOpen(false);
            }
        });

        document.addEventListener('keydown', function (event) {
            if (event.key === 'Escape' && sidebar.classList.contains('open')) {
                setOpen(false);
                toggle.focus();
            }
        });

        // 从窄屏拉宽到桌面时复位抽屉，避免侧栏残留 open 状态
        window.addEventListener('resize', function () {
            if (window.innerWidth > 900 && sidebar.classList.contains('open')) {
                setOpen(false);
            }
        });
    }

    /**
     * 页面加载后统一补齐无障碍语义：
     * 弹窗角色与标题、表单标签关联、错误提示播报、表格滚动区域、提示条状态播报。
     */
    function enhanceAccessibility() {
        document.querySelectorAll('.modal-mask').forEach(function (mask) {
            var dialog = mask.querySelector('.modal');
            if (!dialog) {
                return;
            }
            dialog.setAttribute('role', 'dialog');
            dialog.setAttribute('aria-modal', 'true');
            dialog.setAttribute('tabindex', '-1');
            var title = mask.querySelector('.modal-header span');
            if (title) {
                if (!title.id) {
                    title.id = (mask.id || 'modal') + 'Title';
                }
                dialog.setAttribute('aria-labelledby', title.id);
            }
            mask.querySelectorAll('.close').forEach(function (close) {
                close.setAttribute('role', 'button');
                close.setAttribute('tabindex', '0');
                close.setAttribute('aria-label', '关闭弹窗');
                close.addEventListener('keydown', function (event) {
                    if (event.key === 'Enter' || event.key === ' ') {
                        event.preventDefault();
                        closeModal(mask.id);
                    }
                });
            });
        });

        document.querySelectorAll('.form-row').forEach(function (row) {
            var label = row.querySelector('label');
            var control = row.querySelector('.field input[id], .field select[id], .field textarea[id]');
            if (label && control && !label.getAttribute('for')) {
                label.setAttribute('for', control.id);
            }
        });

        document.querySelectorAll('.field .error[id]').forEach(function (error) {
            var field = error.closest('.field');
            var control = field ? field.querySelector('input, select, textarea') : null;
            if (control) {
                var described = control.getAttribute('aria-describedby');
                control.setAttribute('aria-describedby',
                    described ? described + ' ' + error.id : error.id);
            }
            error.setAttribute('role', 'alert');
            error.setAttribute('aria-live', 'polite');
        });

        document.querySelectorAll('input[placeholder]').forEach(function (input) {
            if (!input.getAttribute('aria-label') && !input.id) {
                input.setAttribute('aria-label', input.getAttribute('placeholder'));
            }
        });

        document.querySelectorAll('.toolbar input[id], .toolbar select[id]').forEach(function (control) {
            if (control.getAttribute('aria-label') || document.querySelector('label[for="' + control.id + '"]')) {
                return;
            }
            var text = control.getAttribute('placeholder') || control.getAttribute('title');
            if (text) {
                control.setAttribute('aria-label', text);
            }
        });

        document.querySelectorAll('table.data-table').forEach(function (table) {
            if (table.closest('.table-wrap')) {
                return;
            }
            var card = table.closest('.card');
            var title = card ? card.querySelector('.card-title') : null;
            var pageTitle = document.querySelector('.page-header h2');
            var name = (title || pageTitle) ? (title || pageTitle).textContent.trim() : '数据';
            var wrap = document.createElement('div');
            wrap.className = 'table-wrap';
            wrap.setAttribute('tabindex', '0');
            wrap.setAttribute('role', 'region');
            wrap.setAttribute('aria-label', name + '表格，可横向滚动查看');
            table.parentNode.insertBefore(wrap, table);
            wrap.appendChild(table);
        });

        var toastEl = document.getElementById('toast');
        if (toastEl) {
            toastEl.setAttribute('role', 'status');
            toastEl.setAttribute('aria-live', 'polite');
        }
    }

    document.addEventListener('DOMContentLoaded', function () {
        setupResponsiveNav();
        enhanceAccessibility();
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
