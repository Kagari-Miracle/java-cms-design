<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="角色管理"/>
<%@ include file="../common/head.jsp" %>
<%@ include file="../common/sidebar.jsp" %>

<div class="page-header">
    <h2>角色管理</h2>
    <span class="hint">角色编码唯一；内置超级管理员不可删除</span>
</div>

<div class="card">
    <div class="toolbar">
        <div class="spacer"></div>
        <button class="btn primary" id="addBtn" type="button">新增角色</button>
    </div>
    <table class="data-table">
        <thead>
        <tr>
            <th style="width:60px;">ID</th>
            <th>角色编码</th>
            <th>角色名称</th>
            <th>描述</th>
            <th style="width:70px;">排序</th>
            <th style="width:80px;">状态</th>
            <th style="width:220px;">操作</th>
        </tr>
        </thead>
        <tbody id="roleRows">
        <tr><td colspan="7" class="empty">加载中…</td></tr>
        </tbody>
    </table>
</div>

<div class="modal-mask" id="roleModal">
    <div class="modal">
        <div class="modal-header">
            <span id="roleModalTitle">新增角色</span>
            <span class="close" data-close="roleModal">×</span>
        </div>
        <div class="modal-body">
            <input type="hidden" id="roleId">
            <div class="form-row">
                <label><span class="required">*</span>角色编码</label>
                <div class="field">
                    <input type="text" id="roleCode" maxlength="50" placeholder="大写字母、数字、下划线，如 CONTENT_EDITOR">
                </div>
            </div>
            <div class="form-row">
                <label><span class="required">*</span>角色名称</label>
                <div class="field">
                    <input type="text" id="roleName" maxlength="50">
                </div>
            </div>
            <div class="form-row">
                <label>描述</label>
                <div class="field">
                    <textarea id="roleDescription" rows="3" maxlength="200"></textarea>
                </div>
            </div>
            <div class="form-row">
                <label>排序</label>
                <div class="field">
                    <input type="number" id="roleSort" value="0" style="width:140px;">
                </div>
            </div>
            <div class="form-row">
                <label>状态</label>
                <div class="field">
                    <select id="roleStatus" style="width:140px;">
                        <option value="1">启用</option>
                        <option value="0">停用</option>
                    </select>
                </div>
            </div>
        </div>
        <div class="modal-footer">
            <button class="btn" type="button" data-close="roleModal">取消</button>
            <button class="btn primary" id="saveRoleBtn" type="button">保存</button>
        </div>
    </div>
</div>

<div class="modal-mask" id="permModal">
    <div class="modal" style="width:640px;">
        <div class="modal-header">
            <span>分配权限 · <span id="permRoleName"></span></span>
            <span class="close" data-close="permModal">×</span>
        </div>
        <div class="modal-body">
            <input type="hidden" id="permRoleId">
            <div class="toolbar" style="margin-bottom:10px;">
                <button class="btn small" id="checkAllBtn" type="button">全选</button>
                <button class="btn small" id="uncheckAllBtn" type="button">清空</button>
                <span class="text-muted" style="font-size:12px;">勾选父节点会同步勾选子节点</span>
            </div>
            <div class="tree" id="permTree"><span class="text-muted">加载中…</span></div>
        </div>
        <div class="modal-footer">
            <button class="btn" type="button" data-close="permModal">取消</button>
            <button class="btn primary" id="savePermBtn" type="button">保存授权</button>
        </div>
    </div>
</div>

<script>
    (function () {
        var roleCache = [];

        function renderRows(roles) {
            var tbody = document.getElementById('roleRows');
            if (!roles || roles.length === 0) {
                tbody.innerHTML = '<tr><td colspan="7" class="empty">暂无数据</td></tr>';
                return;
            }
            tbody.innerHTML = roles.map(function (role) {
                return '<tr>'
                    + '<td>' + role.id + '</td>'
                    + '<td class="mono">' + CMS.escapeHtml(role.roleCode) + '</td>'
                    + '<td>' + CMS.escapeHtml(role.roleName) + '</td>'
                    + '<td>' + CMS.escapeHtml(role.description || '-') + '</td>'
                    + '<td>' + (role.sort == null ? 0 : role.sort) + '</td>'
                    + '<td>' + CMS.statusTag(role.status) + '</td>'
                    + '<td class="nowrap">'
                    + '<button class="btn small" data-action="edit" data-id="' + role.id + '">编辑</button> '
                    + '<button class="btn small" data-action="perm" data-id="' + role.id + '">分配权限</button> '
                    + '<button class="btn small danger" data-action="delete" data-id="' + role.id + '">删除</button>'
                    + '</td>'
                    + '</tr>';
            }).join('');
        }

        function load() {
            CMS.request('/api/roles').then(function (roles) {
                roleCache = roles || [];
                renderRows(roleCache);
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function openCreate() {
            document.getElementById('roleModalTitle').textContent = '新增角色';
            document.getElementById('roleId').value = '';
            document.getElementById('roleCode').value = '';
            document.getElementById('roleCode').disabled = false;
            document.getElementById('roleName').value = '';
            document.getElementById('roleDescription').value = '';
            document.getElementById('roleSort').value = '0';
            document.getElementById('roleStatus').value = '1';
            CMS.openModal('roleModal');
        }

        function openEdit(id) {
            var role = roleCache.filter(function (item) { return item.id === id; })[0];
            if (!role) { return; }
            document.getElementById('roleModalTitle').textContent = '编辑角色';
            document.getElementById('roleId').value = role.id;
            document.getElementById('roleCode').value = role.roleCode;
            document.getElementById('roleCode').disabled = role.id === 1;
            document.getElementById('roleName').value = role.roleName;
            document.getElementById('roleDescription').value = role.description || '';
            document.getElementById('roleSort').value = role.sort == null ? 0 : role.sort;
            document.getElementById('roleStatus').value = String(role.status);
            CMS.openModal('roleModal');
        }

        function saveRole() {
            var id = document.getElementById('roleId').value;
            var body = {
                id: id ? Number(id) : null,
                roleCode: document.getElementById('roleCode').value.trim(),
                roleName: document.getElementById('roleName').value.trim(),
                description: document.getElementById('roleDescription').value.trim(),
                sort: Number(document.getElementById('roleSort').value || 0),
                status: Number(document.getElementById('roleStatus').value)
            };
            if (!body.roleCode || !body.roleName) {
                CMS.toast('角色编码和名称为必填项', true);
                return;
            }
            CMS.request('/api/roles', { method: id ? 'PUT' : 'POST', body: body }).then(function () {
                CMS.closeModal('roleModal');
                CMS.toast('保存成功');
                load();
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function deleteRole(id) {
            if (!window.confirm('确认删除该角色？')) { return; }
            CMS.request('/api/roles/' + id, { method: 'DELETE' }).then(function () {
                CMS.toast('已删除');
                load();
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function renderTree(nodes) {
            return (nodes || []).map(function (node) {
                var children = node.children && node.children.length > 0
                    ? '<div class="tree-children">' + renderTree(node.children) + '</div>' : '';
                return '<div class="tree-node">'
                    + '<label class="node-label"><input type="checkbox" class="perm-check" value="' + node.id + '">'
                    + CMS.escapeHtml(node.name) + '</label>'
                    + children
                    + '</div>';
            }).join('');
        }

        function openPerm(id) {
            var role = roleCache.filter(function (item) { return item.id === id; })[0];
            document.getElementById('permRoleId').value = id;
            document.getElementById('permRoleName').textContent = role ? role.roleName : '';
            document.getElementById('permTree').innerHTML = '<span class="text-muted">加载中…</span>';
            CMS.openModal('permModal');
            Promise.all([
                CMS.request('/api/permissions/tree'),
                CMS.request('/api/roles/' + id + '/permissions')
            ]).then(function (results) {
                document.getElementById('permTree').innerHTML = renderTree(results[0]);
                var selected = (results[1] || []).map(String);
                document.querySelectorAll('.perm-check').forEach(function (box) {
                    box.checked = selected.indexOf(String(box.value)) >= 0;
                });
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        function savePerm() {
            var id = document.getElementById('permRoleId').value;
            var ids = Array.prototype.slice.call(document.querySelectorAll('.perm-check:checked'))
                .map(function (box) { return Number(box.value); });
            CMS.request('/api/roles/' + id + '/permissions', {
                method: 'PUT',
                body: { permissionIds: ids }
            }).then(function () {
                CMS.closeModal('permModal');
                CMS.toast('授权已保存，相关用户下次请求生效');
            }).catch(function (e) {
                CMS.toast(e.message, true);
            });
        }

        document.getElementById('addBtn').addEventListener('click', openCreate);
        document.getElementById('saveRoleBtn').addEventListener('click', saveRole);
        document.getElementById('savePermBtn').addEventListener('click', savePerm);
        document.getElementById('checkAllBtn').addEventListener('click', function () {
            document.querySelectorAll('.perm-check').forEach(function (box) { box.checked = true; });
        });
        document.getElementById('uncheckAllBtn').addEventListener('click', function () {
            document.querySelectorAll('.perm-check').forEach(function (box) { box.checked = false; });
        });

        document.getElementById('roleRows').addEventListener('click', function (event) {
            var btn = event.target.closest('button[data-action]');
            if (!btn) { return; }
            var id = Number(btn.getAttribute('data-id'));
            var action = btn.getAttribute('data-action');
            if (action === 'edit') { openEdit(id); }
            if (action === 'perm') { openPerm(id); }
            if (action === 'delete') { deleteRole(id); }
        });

        document.getElementById('permTree').addEventListener('change', function (event) {
            if (!event.target.classList.contains('perm-check')) { return; }
            var wrapper = event.target.closest('.tree-node');
            if (!wrapper) { return; }
            var checked = event.target.checked;
            wrapper.querySelectorAll('.perm-check').forEach(function (box) {
                box.checked = checked;
            });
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
