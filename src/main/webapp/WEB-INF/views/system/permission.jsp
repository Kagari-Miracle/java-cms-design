<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="权限菜单"/>
<%@ include file="../common/head.jsp" %>
<%@ include file="../common/sidebar.jsp" %>

<div class="page-header">
    <h2>权限菜单</h2>
    <span class="hint">菜单、按钮、接口统一建模；删除前校验子节点与角色引用</span>
</div>

<div class="card">
    <div class="toolbar">
        <div class="spacer"></div>
        <button class="btn primary" id="addBtn" type="button">新增顶级权限</button>
    </div>
    <table class="data-table">
        <thead>
        <tr>
            <th>权限名称</th>
            <th>权限标识</th>
            <th style="width:80px;">类型</th>
            <th>路由 / 接口</th>
            <th style="width:80px;">方法</th>
            <th style="width:70px;">排序</th>
            <th style="width:80px;">状态</th>
            <th style="width:230px;">操作</th>
        </tr>
        </thead>
        <tbody id="permRows">
        <tr><td colspan="8" class="empty">加载中…</td></tr>
        </tbody>
    </table>
</div>

<div class="modal-mask" id="permFormModal">
    <div class="modal">
        <div class="modal-header">
            <span id="permFormTitle">新增权限</span>
            <span class="close" data-close="permFormModal">×</span>
        </div>
        <div class="modal-body">
            <input type="hidden" id="permId">
            <div class="form-row">
                <label>父权限</label>
                <div class="field">
                    <select id="parentId" style="width:100%;">
                        <option value="0">顶级</option>
                    </select>
                </div>
            </div>
            <div class="form-row">
                <label><span class="required">*</span>权限名称</label>
                <div class="field">
                    <input type="text" id="permName" maxlength="50">
                </div>
            </div>
            <div class="form-row">
                <label><span class="required">*</span>权限标识</label>
                <div class="field">
                    <input type="text" id="permCode" maxlength="100" placeholder="如 article:audit">
                </div>
            </div>
            <div class="form-row">
                <label><span class="required">*</span>类型</label>
                <div class="field">
                    <select id="permType" style="width:160px;">
                        <option value="1">菜单</option>
                        <option value="2">按钮</option>
                        <option value="3">接口</option>
                    </select>
                </div>
            </div>
            <div class="form-row">
                <label>路由 / 接口</label>
                <div class="field">
                    <input type="text" id="permPath" maxlength="200" placeholder="菜单填 /system/user，接口填 /api/users">
                </div>
            </div>
            <div class="form-row">
                <label>HTTP 方法</label>
                <div class="field">
                    <select id="httpMethod" style="width:160px;">
                        <option value="">无</option>
                        <option value="GET">GET</option>
                        <option value="POST">POST</option>
                        <option value="PUT">PUT</option>
                        <option value="DELETE">DELETE</option>
                    </select>
                </div>
            </div>
            <div class="form-row">
                <label>图标</label>
                <div class="field">
                    <input type="text" id="permIcon" maxlength="50" placeholder="选填">
                </div>
            </div>
            <div class="form-row">
                <label>排序</label>
                <div class="field">
                    <input type="number" id="permSort" value="0" style="width:140px;">
                </div>
            </div>
            <div class="form-row">
                <label>可见</label>
                <div class="field">
                    <select id="permVisible" style="width:140px;">
                        <option value="1">显示</option>
                        <option value="0">隐藏</option>
                    </select>
                </div>
            </div>
            <div class="form-row">
                <label>状态</label>
                <div class="field">
                    <select id="permStatus" style="width:140px;">
                        <option value="1">启用</option>
                        <option value="0">停用</option>
                    </select>
                </div>
            </div>
        </div>
        <div class="modal-footer">
            <button class="btn" type="button" data-close="permFormModal">取消</button>
            <button class="btn primary" id="savePermBtn" type="button">保存</button>
        </div>
    </div>
</div>

<script>
    (function () {
        var flat = [];
        var byId = {};

        function typeTag(type) {
            if (type === 1) { return '<span class="tag">菜单</span>'; }
            if (type === 2) { return '<span class="tag orange">按钮</span>'; }
            return '<span class="tag gray">接口</span>';
        }

        function buildTree(list) {
            var map = {};
            var roots = [];
            list.forEach(function (item) {
                item.children = [];
                map[item.id] = item;
            });
            list.forEach(function (item) {
                var parent = item.parentId ? map[item.parentId] : null;
                if (parent) { parent.children.push(item); } else { roots.push(item); }
            });
            return roots;
        }

        function renderRows(nodes, depth) {
            var html = '';
            (nodes || []).forEach(function (node) {
                var prefix = depth > 0 ? new Array(depth + 1).join('&nbsp;&nbsp;&nbsp;') + '└ ' : '';
                var title = node.permType === 1 ? '<strong>' + CMS.escapeHtml(node.permName) + '</strong>'
                    : CMS.escapeHtml(node.permName);
                html += '<tr>'
                    + '<td>' + prefix + title + '</td>'
                    + '<td class="mono">' + CMS.escapeHtml(node.permCode) + '</td>'
                    + '<td>' + typeTag(node.permType) + '</td>'
                    + '<td class="mono">' + CMS.escapeHtml(node.path || '-') + '</td>'
                    + '<td class="mono">' + CMS.escapeHtml(node.httpMethod || '-') + '</td>'
                    + '<td>' + (node.sort == null ? 0 : node.sort) + '</td>'
                    + '<td>' + CMS.statusTag(node.status) + '</td>'
                    + '<td class="nowrap">'
                    + '<button class="btn small" data-action="child" data-id="' + node.id + '">加子级</button> '
                    + '<button class="btn small" data-action="edit" data-id="' + node.id + '">编辑</button> '
                    + '<button class="btn small danger" data-action="delete" data-id="' + node.id + '">删除</button>'
                    + '</td>'
                    + '</tr>';
                if (node.children && node.children.length > 0) {
                    html += renderRows(node.children, depth + 1);
                }
            });
            return html;
        }

        function fillParentOptions(excludeId) {
            var select = document.getElementById('parentId');
            var options = ['<option value="0">顶级</option>'];
            flat.forEach(function (item) {
                if (excludeId && item.id === excludeId) { return; }
                if (item.permType !== 1) { return; }
                var indent = new Array((item._depth || 0) + 1).join('　');
                options.push('<option value="' + item.id + '">' + indent + CMS.escapeHtml(item.permName) + '</option>');
            });
            select.innerHTML = options.join('');
        }

        function computeDepth(nodes, depth) {
            nodes.forEach(function (node) {
                node._depth = depth;
                computeDepth(node.children || [], depth + 1);
            });
        }
        function load() {
            CMS.request('/api/permissions').then(function (list) {
                flat = list || [];
                byId = {};
                flat.forEach(function (item) { byId[item.id] = item; });
                var tree = buildTree(flat.map(function (item) {
                    return Object.assign({}, item);
                }));
                var depthMap = {};
                (function walk(nodes, depth) {
                    nodes.forEach(function (node) {
                        depthMap[node.id] = depth;
                        walk(node.children || [], depth + 1);
                    });
                })(tree, 0);
                flat.forEach(function (item) {
                    item._depth = depthMap[item.id] || 0;
                });
                document.getElementById('permRows').innerHTML = renderRows(tree, 0)
                    || '<tr><td colspan="8" class="empty">暂无数据</td></tr>';
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function openForm(id, parentId) {
            var item = id ? byId[id] : null;
            document.getElementById('permFormTitle').textContent = id ? '编辑权限' : '新增权限';
            document.getElementById('permId').value = id || '';
            fillParentOptions(id);
            document.getElementById('parentId').value = String(parentId || (item ? item.parentId : 0) || 0);
            document.getElementById('permName').value = item ? item.permName : '';
            document.getElementById('permCode').value = item ? item.permCode : '';
            document.getElementById('permType').value = String(item ? item.permType : (parentId ? 2 : 1));
            document.getElementById('permPath').value = item ? (item.path || '') : '';
            document.getElementById('httpMethod').value = item ? (item.httpMethod || '') : '';
            document.getElementById('permIcon').value = item ? (item.icon || '') : '';
            document.getElementById('permSort').value = item && item.sort != null ? item.sort : 0;
            document.getElementById('permVisible').value = String(item && item.visible != null ? item.visible : 1);
            document.getElementById('permStatus').value = String(item && item.status != null ? item.status : 1);
            CMS.openModal('permFormModal');
        }

        function save() {
            var id = document.getElementById('permId').value;
            var body = {
                id: id ? Number(id) : null,
                parentId: Number(document.getElementById('parentId').value || 0),
                permName: document.getElementById('permName').value.trim(),
                permCode: document.getElementById('permCode').value.trim(),
                permType: Number(document.getElementById('permType').value),
                path: document.getElementById('permPath').value.trim(),
                httpMethod: document.getElementById('httpMethod').value,
                icon: document.getElementById('permIcon').value.trim(),
                sort: Number(document.getElementById('permSort').value || 0),
                visible: Number(document.getElementById('permVisible').value),
                status: Number(document.getElementById('permStatus').value)
            };
            if (!body.permName || !body.permCode) {
                CMS.toast('权限名称和标识为必填项', true);
                return;
            }
            CMS.request('/api/permissions', { method: id ? 'PUT' : 'POST', body: body }).then(function () {
                CMS.closeModal('permFormModal');
                CMS.toast('保存成功');
                load();
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function remove(id) {
            if (!window.confirm('确认删除该权限？存在子节点或被角色引用时会被拒绝。')) { return; }
            CMS.request('/api/permissions/' + id, { method: 'DELETE' }).then(function () {
                CMS.toast('已删除');
                load();
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        document.getElementById('addBtn').addEventListener('click', function () { openForm(null, 0); });
        document.getElementById('savePermBtn').addEventListener('click', save);
        document.getElementById('permRows').addEventListener('click', function (event) {
            var btn = event.target.closest('button[data-action]');
            if (!btn) { return; }
            var id = Number(btn.getAttribute('data-id'));
            var action = btn.getAttribute('data-action');
            if (action === 'child') { openForm(null, id); }
            if (action === 'edit') { openForm(id, null); }
            if (action === 'delete') { remove(id); }
        });
        document.querySelectorAll('[data-close]').forEach(function (el) {
            el.addEventListener('click', function () {
                CMS.closeModal(el.getAttribute('data-close'));
            });
        });

        load();
    })();
</script>

<%@ include file="../common/footer.jsp" %>
