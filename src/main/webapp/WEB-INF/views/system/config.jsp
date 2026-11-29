<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="系统配置"/>
<%@ include file="../common/head.jsp" %>
<%@ include file="../common/sidebar.jsp" %>

<div class="page-header">
    <div>
        <h2>系统配置</h2>
        <span class="hint">配置持久化在 war 之外的属性文件，保存后立即写入并刷新本地缓存</span>
    </div>
    <div class="actions">
        <button class="btn" id="reloadBtn" type="button">重新加载</button>
        <button class="btn primary" id="saveBtn" type="button" style="display:none;">保存配置</button>
    </div>
</div>

<div class="card">
    <div class="config-meta">
        配置文件：<span class="mono" id="configFilePath">加载中…</span>
        <span style="margin-left:14px;">最近加载：<span id="configLoadedAt">-</span></span>
    </div>
    <p class="text-muted" style="font-size:12px; margin:8px 0 0;">
        敏感项使用 <span class="mono">******</span> 回显，保持该值提交表示不修改原值。
        配置缓存有效期 300 秒，保存成功后立即失效。
    </p>
</div>

<div id="configGroups">
    <div class="card"><span class="text-muted">加载中…</span></div>
</div>

<script>
    (function () {
        var canEdit = false;

        function escapeAttr(value) {
            return CMS.escapeHtml(value === null || value === undefined ? '' : String(value))
                .replace(/"/g, '&quot;');
        }

        function renderControl(item) {
            var key = escapeAttr(item.key);
            if (item.type === 'boolean') {
                var trueSelected = String(item.value) === 'true' ? ' selected' : '';
                var falseSelected = String(item.value) === 'true' ? '' : ' selected';
                return '<select data-config-key="' + key + '" data-config-type="boolean">'
                    + '<option value="true"' + trueSelected + '>开启</option>'
                    + '<option value="false"' + falseSelected + '>关闭</option>'
                    + '</select>';
            }
            if (item.type === 'number') {
                return '<input type="number" min="0" data-config-key="' + key
                    + '" data-config-type="number" value="' + escapeAttr(item.value) + '">';
            }
            if (item.type === 'password') {
                return '<input type="password" data-config-key="' + key
                    + '" data-config-type="password" value="' + escapeAttr(item.value)
                    + '" placeholder="未配置时留空">';
            }
            return '<input type="text" maxlength="500" data-config-key="' + key
                + '" data-config-type="text" value="' + escapeAttr(item.value) + '">';
        }

        function renderGroups(groups) {
            var container = document.getElementById('configGroups');
            if (!groups || groups.length === 0) {
                container.innerHTML = '<div class="card"><span class="text-muted">暂无配置项</span></div>';
                return;
            }
            container.innerHTML = groups.map(function (group) {
                var items = (group.items || []).map(function (item) {
                    return '<div class="config-item">'
                        + '<label>' + CMS.escapeHtml(item.label)
                        + (item.sensitive ? ' <span class="sensitive-mark">敏感</span>' : '')
                        + '</label>'
                        + '<div class="desc">' + CMS.escapeHtml(item.description || '') + '</div>'
                        + renderControl(item)
                        + '<div class="config-key mono">' + CMS.escapeHtml(item.key) + '</div>'
                        + '</div>';
                }).join('');
                return '<div class="card config-group">'
                    + '<div class="page-header" style="margin-bottom:12px;">'
                    + '<h2 class="card-title">' + CMS.escapeHtml(group.groupLabel) + '</h2>'
                    + '<span class="text-muted" style="font-size:12px;">' + group.items.length + ' 项</span>'
                    + '</div>'
                    + '<div class="config-grid">' + items + '</div>'
                    + '</div>';
            }).join('');
        }

        function applyPage(data) {
            document.getElementById('configFilePath').textContent = data.filePath || '-';
            document.getElementById('configLoadedAt').textContent = data.loadedAt || '-';
            renderGroups(data.groups);
        }

        function load() {
            CMS.request('/api/configs').then(applyPage).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function save() {
            var items = [];
            document.querySelectorAll('[data-config-key]').forEach(function (input) {
                items.push({ key: input.getAttribute('data-config-key'), value: input.value });
            });
            if (items.length === 0) {
                CMS.toast('没有可保存的配置项', true);
                return;
            }
            var button = document.getElementById('saveBtn');
            button.disabled = true;
            button.textContent = '保存中…';
            CMS.request('/api/configs', {
                method: 'PUT',
                body: JSON.stringify({ items: items })
            }).then(function (data) {
                applyPage(data);
                CMS.toast('配置已保存并生效');
            }).catch(function (e) {
                CMS.toast(e.message, true);
            }).then(function () {
                button.disabled = false;
                button.textContent = '保存配置';
            });
        }

        document.getElementById('reloadBtn').addEventListener('click', load);
        document.getElementById('saveBtn').addEventListener('click', save);

        CMS.userReady.then(function () {
            canEdit = CMS.hasPermission('config:edit');
            document.getElementById('saveBtn').style.display = canEdit ? '' : 'none';
            load();
        });
    })();
</script>

<%@ include file="../common/footer.jsp" %>
